package filters

import filters.AccessLogFilter.{Command, Execute, behavior}
import net.logstash.logback.argument.StructuredArguments.kv
import org.apache.pekko.stream.Materializer
import play.api.mvc.{Filter, RequestHeader, Result}

import java.security.SecureRandom
import javax.inject.{Inject, Singleton}
import scala.util.{Failure, Random, Success, Try}
import scala.concurrent.{ExecutionContext, Future}
import org.apache.pekko.actor.typed.scaladsl.AskPattern.Askable
import org.apache.pekko.actor.typed.scaladsl.Behaviors
import org.apache.pekko.actor.typed.scaladsl.adapter.ClassicActorSystemOps
import org.apache.pekko.actor.typed.{ActorRef, Behavior, Scheduler}
import org.apache.pekko.util.Timeout

import scala.concurrent.duration.DurationInt
import org.apache.pekko.actor.{ActorSystem => ClassicActorSystem}

@Singleton
class AccessLogFilter @Inject() (actorSystem: ClassicActorSystem)(implicit val mat: Materializer) extends Filter {
  implicit private val timeout: Timeout =
    Timeout(30.seconds)
  implicit private val scheduler: Scheduler = actorSystem.toTyped.scheduler
  implicit private val ex: ExecutionContext = mat.executionContext

  private val random = new Random(new SecureRandom())
  private val actorRef: ActorRef[Command] =
    actorSystem.spawn(
      behavior,
      "access-log-filter"
    )

  override def apply(f: RequestHeader => Future[Result])(rh: RequestHeader): Future[Result] = {
    val traceId = random.alphanumeric.take(8).mkString

    (actorRef ? { replyTo: ActorRef[Try[Result]] =>
      Execute(f, rh, traceId, replyTo)
    }).flatMap(Future.fromTry)
  }
}

object AccessLogFilter {
  sealed trait Command

  final case class Execute(
      f: RequestHeader => Future[Result],
      rh: RequestHeader,
      traceId: String,
      replyTo: ActorRef[Try[Result]]
  ) extends Command

  private final case class Completed(
      traceId: String,
      rh: RequestHeader,
      replyTo: ActorRef[Try[Result]],
      result: Result
  ) extends Command

  private final case class Failed(traceId: String, rh: RequestHeader, replyTo: ActorRef[Try[Result]], ex: Throwable) extends Command

  def behavior: Behavior[Command] =
    Behaviors.withMdc[Command](
      mdcForMessage = {
        case Execute(_, _, traceId, _) =>
          Map("traceId" -> traceId)

        case Completed(traceId, _, _, _) =>
          Map("traceId" -> traceId)

        case Failed(traceId, _, _, _) =>
          Map("traceId" -> traceId)
      }: Command => Map[String, String]
    ) {
      Behaviors.setup { context =>
        Behaviors.receiveMessage {
          case Execute(f, rh, traceId, replyTo) =>
            context.log.info(
              "Request: {} {}",
              kv("method", rh.method),
              kv("uri", rh.uri)
            )

            context.pipeToSelf(f(rh)) {
              case Failure(ex) => Failed(traceId, rh, replyTo, ex)
              case Success(value) => Completed(traceId, rh, replyTo, value)
            }

            Behaviors.same

          case Completed(_, rh, replyTo, result) =>
            context.log.info(
              "Response: {} {} ({})",
              kv("method", rh.method),
              kv("uri", rh.uri),
              kv("status", result.header.status)
            )

            replyTo ! Success(result)
            Behaviors.same

          case Failed(_, rh, replyTo, e) =>
            context.log.error(
              "Response failed: {} {}",
              kv("method", rh.method),
              kv("uri", rh.uri),
              e
            )
            replyTo ! Failure(e)
            Behaviors.same
        }
      }
    }
}
