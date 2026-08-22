package actions

import logging.TraceContext
import play.api.i18n.MessagesApi
import play.api.mvc._

import javax.inject.Inject
import scala.concurrent.{ExecutionContext, Future}

class MdcMessagesActionBuilder @Inject() (val parser: BodyParsers.Default, messagesApi: MessagesApi)(implicit
    val executionContext: ExecutionContext
) extends MessagesActionBuilder {

  override def invokeBlock[A](
      request: Request[A],
      block: MessagesRequest[A] => Future[Result]
  ): Future[Result] =
    TraceContext.withRequestTraceId(request) {
      block(new MessagesRequest[A](request, messagesApi))
    }
}
