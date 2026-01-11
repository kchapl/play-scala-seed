package models

import play.api.libs.json._

case class GeneralInfo(id: String, name: String)
object GeneralInfo {
  implicit val format: Format[GeneralInfo] = Json.format[GeneralInfo]
}

case class ActivityStats(id: String, loginCount: Int)
object ActivityStats {
  implicit val format: Format[ActivityStats] = Json.format[ActivityStats]
}

case class SocialStats(id: String, friendsCount: Int)
object SocialStats {
  implicit val format: Format[SocialStats] = Json.format[SocialStats]
}

case class AggregatedData(id: String, name: Option[String], loginCount: Option[Int], friendsCount: Option[Int])
