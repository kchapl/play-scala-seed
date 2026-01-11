package controllers

import play.api._
import play.api.mvc._
import play.api.cache.AsyncCacheApi
import play.api.data._
import play.api.data.Forms._
import scala.concurrent.{ExecutionContext, Future}

class WordController(
    val controllerComponents: ControllerComponents,
    cache: AsyncCacheApi
)(implicit ec: ExecutionContext)
    extends BaseController
    with play.api.i18n.I18nSupport {

  val wordForm = Form(
    single(
      "word" -> nonEmptyText
    )
  )

  def addWord() = Action { implicit request: Request[AnyContent] =>
    Ok(views.html.words.add(wordForm))
  }

  def saveVerb() = Action.async { implicit request: Request[AnyContent] =>
    handleSave("verbs")
  }

  def saveNoun() = Action.async { implicit request: Request[AnyContent] =>
    handleSave("nouns")
  }

  def saveAdjective() = Action.async { implicit request: Request[AnyContent] =>
    handleSave("adjectives")
  }

  private def handleSave(cacheKey: String)(implicit request: Request[AnyContent]) = {
    wordForm
      .bindFromRequest()
      .fold(
        formWithErrors => {
          Future.successful(BadRequest(views.html.words.add(formWithErrors)))
        },
        word => {
          cache.get[Seq[String]](cacheKey).flatMap { maybeWords =>
            val currentWords = maybeWords.getOrElse(Seq.empty)
            val newWords = currentWords :+ word
            cache.set(cacheKey, newWords).map { _ =>
              Redirect(routes.WordController.listWords())
            }
          }
        }
      )
  }

  def listWords() = Action.async { implicit request: Request[AnyContent] =>
    val verbsFuture = cache.get[Seq[String]]("verbs")
    val nounsFuture = cache.get[Seq[String]]("nouns")
    val adjectivesFuture = cache.get[Seq[String]]("adjectives")

    for {
      verbs <- verbsFuture
      nouns <- nounsFuture
      adjectives <- adjectivesFuture
    } yield {
      val allWords = verbs.getOrElse(Seq.empty) ++ nouns.getOrElse(Seq.empty) ++ adjectives.getOrElse(Seq.empty)
      Ok(views.html.words.list(allWords))
    }
  }
}
