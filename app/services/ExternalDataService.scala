package services

import cats.effect.IO
import cats.effect.unsafe.IORuntime
import fs2.Stream
import play.api.cache._
import play.api.libs.ws._
import scala.concurrent.{ExecutionContext, Future}
import scala.concurrent.duration._
import models._

class ExternalDataService(
    ws: WSClient,
    cache1: AsyncCacheApi,
    cache2: AsyncCacheApi,
    cache3: AsyncCacheApi
)(implicit ec: ExecutionContext) {

  // We need an IORuntime for unsafeRunAndForget.
  implicit val runtime: IORuntime = IORuntime.global

  // Schedule on startup and every 5 minutes
  (Stream.eval(IO.fromFuture(IO(refreshData()))) ++ Stream
    .fixedRate[IO](5.minutes)
    .evalMap(_ => IO.fromFuture(IO(refreshData())))).compile.drain
    .unsafeRunAndForget()

  // Public method to trigger refresh manually if needed
  def refreshData(): Future[Unit] = {
    val f1 = fetchApi1().flatMap { items =>
      val ops = items.map(i => cache1.set(i.id, i)) :+ cache1.set("all_ids", items.map(_.id))
      Future.sequence(ops)
    }
    val f2 = fetchApi2().flatMap { items =>
      val ops = items.map(i => cache2.set(i.id, i))
      Future.sequence(ops)
    }
    val f3 = fetchApi3().flatMap { items =>
      val ops = items.map(i => cache3.set(i.id, i))
      Future.sequence(ops)
    }

    // Parallel execution is inherent because f1, f2, f3 are started immediately
    Future.sequence(Seq(f1, f2, f3)).map(_ => ())
  }

  // Mock API calls
  private def fetchApi1(): Future[Seq[GeneralInfo]] = Future {
    // Simulate network delay
    Thread.sleep(100)
    Seq(
      GeneralInfo("1", "Alice"),
      GeneralInfo("2", "Bob"),
      GeneralInfo("3", "Charlie"),
      GeneralInfo("4", "David"),
      GeneralInfo("5", "Eve")
    )
  }

  private def fetchApi2(): Future[Seq[ActivityStats]] = Future {
    Thread.sleep(150)
    Seq(
      ActivityStats("1", 100),
      ActivityStats("2", 5),
      ActivityStats("3", 20),
      ActivityStats("4", 999),
      ActivityStats("5", 0)
    )
  }

  private def fetchApi3(): Future[Seq[SocialStats]] = Future {
    Thread.sleep(200)
    Seq(
      SocialStats("1", 50),
      SocialStats("2", 0),
      SocialStats("3", 10),
      SocialStats("4", 150),
      SocialStats("5", 2)
    )
  }

  // Accessor for the controller
  def getAggregatedData(id: String): Future[AggregatedData] = {
    val f1 = cache1.get[GeneralInfo](id)
    val f2 = cache2.get[ActivityStats](id)
    val f3 = cache3.get[SocialStats](id)

    for {
      c1 <- f1
      c2 <- f2
      c3 <- f3
    } yield AggregatedData(id, c1.map(_.name), c2.map(_.loginCount), c3.map(_.friendsCount))
  }

  def getAllIds(): Future[Seq[String]] = {
    cache1.get[Seq[String]]("all_ids").map(_.getOrElse(Seq.empty))
  }
}
