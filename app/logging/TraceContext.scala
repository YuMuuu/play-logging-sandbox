package logging

import org.slf4j.MDC
import play.api.libs.typedmap.TypedKey
import play.api.mvc.RequestHeader

object TraceContext {
  val TraceIdAttr: TypedKey[String] = TypedKey[String]("traceId")
  val MdcTraceIdKey: String = "traceId"

  def withRequestTraceId[A](request: RequestHeader)(body: => A): A =
    request.attrs.get(TraceIdAttr) match {
      case Some(traceId) => withTraceId(traceId)(body)
      case None          => body
    }

  def withTraceId[A](traceId: String)(body: => A): A = {
    val beforeContext = MDC.getCopyOfContextMap
    MDC.put(MdcTraceIdKey, traceId)

    try {
      body
    } finally {
      if (beforeContext == null) {
        MDC.clear()
      } else {
        MDC.setContextMap(beforeContext)
      }
    }
  }
}
