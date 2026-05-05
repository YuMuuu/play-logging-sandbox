package filters

import org.apache.pekko.stream.Materializer
import play.api.mvc.{Filter, RequestHeader, Result}
import net.logstash.logback.argument.StructuredArguments.kv
import org.slf4j.{LoggerFactory, MDC}

import java.security.SecureRandom
import java.util.concurrent.atomic.AtomicLong
import javax.inject.{Inject, Singleton}
import scala.concurrent.{ExecutionContext, Future}
import scala.util.Random

@Singleton
class AccessLogFilter @Inject() (implicit val mat: Materializer, ec: ExecutionContext) extends Filter {
  private val random = new Random(new SecureRandom())
  private val accessLogSeq = new AtomicLong(0L)

  private val logger = LoggerFactory.getLogger(this.getClass)

  override def apply(f: RequestHeader => Future[Result])(rh: RequestHeader): Future[Result] = {
    val traceId = random.alphanumeric.take(8).mkString
    val accessLogId = accessLogSeq.incrementAndGet().toString

    MDC.put("traceId", traceId)
    
    logger.info(
      "Request: {} {} {} {} {}",
      kv("accessLogId", accessLogId),
      kv("mdcTraceId", MDC.get("traceId")),
      kv("traceId", traceId),
      kv("method", rh.method),
      kv("uri", rh.uri),

    )
    f(rh).map { result =>
      logger.info(
        "Response: {} {} {} {} {}({}) ",
        kv("accessLogId", accessLogId),
        kv("traceId", traceId),
        kv("mdcTraceId", MDC.get("traceId")),
        kv("method", rh.method),
        kv("uri", rh.uri),
        kv("status", result.header.status),
      )
      result
    }
  }

}
