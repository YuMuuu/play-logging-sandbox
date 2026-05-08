package loaders

import actions.{MdcActionBuilder, MdcMessagesActionBuilder}
import play.api.ApplicationLoader
import play.api.inject.bind
import play.api.inject.guice.{GuiceApplicationLoader, GuiceableModule}
import play.api.mvc.{DefaultActionBuilder, MessagesActionBuilder}

class MdcApplicationLoader extends GuiceApplicationLoader {
  override protected def overrides(context: ApplicationLoader.Context): Seq[GuiceableModule] =
    super.overrides(context) ++ Seq(
      bind[DefaultActionBuilder].to[MdcActionBuilder],
    )
}
