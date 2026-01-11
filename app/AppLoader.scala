import play.api._
import play.api.ApplicationLoader.Context
import play.api.routing.Router
import play.filters.HttpFiltersComponents
import play.api.cache.caffeine.CaffeineCacheComponents
import play.api.libs.ws.ahc.AhcWSComponents
import controllers._
import router.Routes
import services._

class AppLoader extends ApplicationLoader {
  def load(context: Context): Application = {
    new AppComponents(context).application
  }
}

class AppComponents(context: Context)
    extends BuiltInComponentsFromContext(context)
    with HttpFiltersComponents
    with CaffeineCacheComponents
    with AhcWSComponents
    with controllers.AssetsComponents {

  // Create named caches
  lazy val api1Cache = cacheApi("api1-cache")
  lazy val api2Cache = cacheApi("api2-cache")
  lazy val api3Cache = cacheApi("api3-cache")
  lazy val defaultCacheApi = cacheApi("default")

  // Services
  lazy val externalDataService = new ExternalDataService(
    wsClient,
    api1Cache,
    api2Cache,
    api3Cache
  )(executionContext)

  // Controllers
  lazy val homeController = new HomeController(controllerComponents)
  lazy val dataController = new DataController(
    controllerComponents,
    externalDataService
  )(executionContext)
  lazy val wordController = new WordController(
    controllerComponents,
    defaultCacheApi
  )(executionContext)

  // Router
  lazy val router: Router = new Routes(
    httpErrorHandler,
    homeController,
    assets,
    wordController,
    dataController
  )
}
