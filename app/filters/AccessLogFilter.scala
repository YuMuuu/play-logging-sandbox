package filters

import logging.TraceContext
import org.apache.pekko.stream.Materializer
import play.api.mvc.{Filter, RequestHeader, Result}
import net.logstash.logback.argument.StructuredArguments.kv
import org.slf4j.LoggerFactory

import java.security.SecureRandom
import javax.inject.{Inject, Singleton}
import scala.concurrent.{ExecutionContext, Future}
import scala.util.Random

@Singleton
class AccessLogFilter @Inject() (implicit val mat: Materializer, ec: ExecutionContext) extends Filter {
  private val random = new Random(new SecureRandom())

  private val logger = LoggerFactory.getLogger(this.getClass)

  override def apply(f: RequestHeader => Future[Result])(rh: RequestHeader): Future[Result] = {
    val traceId = random.alphanumeric.take(8).mkString
    val request = rh.addAttr(TraceContext.TraceIdAttr, traceId)

    TraceContext.withTraceId(traceId) {
      logger.info(
        "Request: {} {}",
        kv("method", request.method),
        kv("uri", request.uri)
      )
    }

    TraceContext
      .withTraceId(traceId) {
        f(request)
      }
      .map { result =>
        TraceContext.withTraceId(traceId) {
          logger.info(
            "Response: {} {} ({})",
            kv("method", request.method),
            kv("uri", request.uri),
            kv("status", result.header.status)
          )
        }
        result
      }
  }

}
