package actions

import logging.TraceContext
import play.api.mvc._

import javax.inject.Inject
import scala.concurrent.{ExecutionContext, Future}

class MdcActionBuilder @Inject() (val parser: BodyParsers.Default)(implicit val executionContext: ExecutionContext)
    extends DefaultActionBuilder {

  override def invokeBlock[A](request: Request[A], block: Request[A] => Future[Result]): Future[Result] =
    TraceContext.withRequestTraceId(request) {
      block(request)
    }

}
