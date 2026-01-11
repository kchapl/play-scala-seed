package controllers

import play.api.mvc._
import scala.concurrent.{ExecutionContext, Future}
import services.ExternalDataService

class DataController(
    cc: ControllerComponents,
    dataService: ExternalDataService
)(implicit ec: ExecutionContext)
    extends AbstractController(cc) {

  def index() = Action.async { implicit request =>
    dataService.getAllIds().flatMap { ids =>
      val dataFutures = ids.map(id => dataService.getAggregatedData(id))
      Future.sequence(dataFutures).map { data =>
        Ok(views.html.data.index(data))
      }
    }
  }
}
