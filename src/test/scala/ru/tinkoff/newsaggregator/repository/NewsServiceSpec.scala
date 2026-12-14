package ru.tinkoff.newsaggregator.repository

import cats.effect.IO
import cats.effect.std.UUIDGen
import cats.effect.testing.scalatest.AsyncIOSpec
import org.mockito.Mockito.when
import org.scalatest.EitherValues
import org.scalatest.freespec.AsyncFreeSpec
import org.scalatest.matchers.should.Matchers
import org.scalatestplus.mockito.MockitoSugar
import ru.tinkoff.newsaggregator.api.client.retrying.RetryingNewsClient
import ru.tinkoff.newsaggregator.controller.news.examples.NewsAPIResponseExample.okAPIExample
import ru.tinkoff.newsaggregator.domain.news.News
import ru.tinkoff.newsaggregator.domain.news.NewsCategory.Science
import ru.tinkoff.newsaggregator.domain.news.NewsCountry.{de, us}
import ru.tinkoff.newsaggregator.domain.news.request.CreateNewsRequest
import ru.tinkoff.newsaggregator.domain.news.response.NewsResponse
import ru.tinkoff.newsaggregator.service.NewsService

import java.time.{LocalDate, ZoneId, ZonedDateTime}
import java.util.UUID
import scala.util.chaining._

class NewsServiceSpec
    extends AsyncFreeSpec
    with EitherValues
    with Matchers
    with MockitoSugar
    with AsyncIOSpec {

  "news-api" - {
    "getByKeyWord" - {
      "return correct some news API Response" in {
        NewsService
          .make[IO](
            mock[NewsRepository[IO]],
            mock[RetryingNewsClient[IO]].tap(client =>
              when(client.getByKeyWord("Insider")).thenReturn(IO(Some(okAPIExample))),
            ),
          )
          .getByKeyWord("Insider")
          .asserting(_ shouldEqual Some(okAPIExample))
      }

      "return None of API Response" in {
        NewsService
          .make[IO](
            mock[NewsRepository[IO]],
            mock[RetryingNewsClient[IO]].tap(client =>
              when(client.getByKeyWord("Insider")).thenReturn(IO(None)),
            ),
          )
          .getByKeyWord("Insider")
          .asserting(_ shouldEqual None)
      }
    }

    "getHeadlinesByCategory" - {
      "return correct some news API Response" in {
        NewsService
          .make[IO](
            mock[NewsRepository[IO]],
            mock[RetryingNewsClient[IO]].tap(client =>
              when(client.getHeadlinesByCategory(Science)).thenReturn(IO(Some(okAPIExample))),
            ),
          )
          .getHeadlinesByCategory(Science)
          .asserting(_ shouldEqual Some(okAPIExample))
      }

      "return None of API Response" in {
        NewsService
          .make[IO](
            mock[NewsRepository[IO]],
            mock[RetryingNewsClient[IO]].tap(client =>
              when(client.getHeadlinesByCategory(Science)).thenReturn(IO(None)),
            ),
          )
          .getHeadlinesByCategory(Science)
          .asserting(_ shouldEqual None)
      }
    }

    "getHeadlinesByCountry" - {
      "return correct some news API Response" in {
        NewsService
          .make[IO](
            mock[NewsRepository[IO]],
            mock[RetryingNewsClient[IO]].tap(client =>
              when(client.getHeadlinesByCountry(us)).thenReturn(IO(Some(okAPIExample))),
            ),
          )
          .getHeadlinesByCountry(us)
          .asserting(_ shouldEqual Some(okAPIExample))
      }

      "return None of API Response" in {
        NewsService
          .make[IO](
            mock[NewsRepository[IO]],
            mock[RetryingNewsClient[IO]].tap(client =>
              when(client.getHeadlinesByCountry(de)).thenReturn(IO(None)),
            ),
          )
          .getHeadlinesByCountry(de)
          .asserting(_ shouldEqual None)
      }
    }
  }

  "db" - {
    "create" - {
      "return news response" in {
        NewsService
          .make[IO](
            mock[NewsRepository[IO]].tap(repo =>
              when(
                repo.create(
                  News.fromCreateNews(
                    UUID.fromString("11111111-1111-1111-1111-111111111111"),
                    CreateNewsRequest(
                      source_id = Some("business-insider"),
                      source_name = "business-insider",
                      author = Some("prosen@insider.com (Phil Rosen)"),
                      title =
                        "We have no intention of selling': El Salvador's millennial president touts the country's bitcoin investment as the token soars",
                      description = Some(
                        "Nayib Bukele said if El Salvador sold all its bitcoin at current prices, it would recover 100% of its investment and see a profit more than $3,600,000.",
                      ),
                      url =
                        "https://markets.businessinsider.com/news/currencies/bitcoin-price-el-salvador-bukele-millennial-president-profits-crypto-btc-2023-12",
                      urlToImage = Some(
                        "https://i.insider.com/656de75b58e7c0c29a29222b?width=1200&format=jpeg",
                      ),
                      publishedAt = ZonedDateTime.parse("2023-12-04T15:52:51Z"),
                      content = Some(
                        "Bitcoin breached $42,000 on Monday for the first time in 20 months, and El Salvador's millennial president Nayib " +
                          "Bukele took to X to tout his country's investment in the crypto amid the big gains. \\r\\n… [+1237 chars]",
                      ),
                    ),
                  ),
                ),
              ).thenReturn(IO(1L)),
            ),
            mock[RetryingNewsClient[IO]],
          )(
            mock[UUIDGen[IO]].tap(gen =>
              when(gen.randomUUID).thenReturn(
                IO.pure(UUID.fromString("11111111-1111-1111-1111-111111111111")),
              ),
            ),
            implicitly[cats.FlatMap[IO]],
          )
          .create(
            CreateNewsRequest(
              source_id = Some("business-insider"),
              source_name = "business-insider",
              author = Some("prosen@insider.com (Phil Rosen)"),
              title =
                "We have no intention of selling': El Salvador's millennial president touts the country's bitcoin investment as the token soars",
              description = Some(
                "Nayib Bukele said if El Salvador sold all its bitcoin at current prices, it would recover 100% of its investment and see a profit more than $3,600,000.",
              ),
              url =
                "https://markets.businessinsider.com/news/currencies/bitcoin-price-el-salvador-bukele-millennial-president-profits-crypto-btc-2023-12",
              urlToImage =
                Some("https://i.insider.com/656de75b58e7c0c29a29222b?width=1200&format=jpeg"),
              publishedAt = ZonedDateTime.parse("2023-12-04T15:52:51Z"),
              content = Some(
                "Bitcoin breached $42,000 on Monday for the first time in 20 months, and El Salvador's millennial president Nayib " +
                  "Bukele took to X to tout his country's investment in the crypto amid the big gains. \\r\\n… [+1237 chars]",
              ),
            ),
          )
          .asserting(
            _ shouldEqual News
              .fromCreateNews(
                UUID.fromString("11111111-1111-1111-1111-111111111111"),
                CreateNewsRequest(
                  source_id = Some("business-insider"),
                  source_name = "business-insider",
                  author = Some("prosen@insider.com (Phil Rosen)"),
                  title =
                    "We have no intention of selling': El Salvador's millennial president touts the country's bitcoin investment as the token soars",
                  description = Some(
                    "Nayib Bukele said if El Salvador sold all its bitcoin at current prices, it would recover 100% of its investment and see a profit more than $3,600,000.",
                  ),
                  url =
                    "https://markets.businessinsider.com/news/currencies/bitcoin-price-el-salvador-bukele-millennial-president-profits-crypto-btc-2023-12",
                  urlToImage =
                    Some("https://i.insider.com/656de75b58e7c0c29a29222b?width=1200&format=jpeg"),
                  publishedAt = ZonedDateTime.parse("2023-12-04T15:52:51Z"),
                  content = Some(
                    "Bitcoin breached $42,000 on Monday for the first time in 20 months, and El Salvador's millennial president Nayib " +
                      "Bukele took to X to tout his country's investment in the crypto amid the big gains. \\r\\n… [+1237 chars]",
                  ),
                ),
              )
              .toResponse,
          )
      }
    }

    "get" - {
      "return news response" in {
        NewsService
          .make[IO](
            mock[NewsRepository[IO]].tap(repo =>
              when(repo.get(UUID.fromString("93e9c52a-6a88-11ee-8c99-0242ac120002"))).thenReturn(
                IO(
                  Some(
                    NewsResponse(
                      UUID.fromString("93e9c52a-6a88-11ee-8c99-0242ac120002"),
                      Some("business-insider"),
                      "business-insider",
                      Some("Dan DeFrancesco"),
                      "Bitcoin is back (sort of)",
                      Some(
                        "A recent surge in bitcoin's price is the latest win for what has quietly been a strong year for crypto.",
                      ),
                      "https://www.businessinsider.com/news-today-november-10-bitcoin-etf-market-ether-crypto-2023-11",
                      Some("https://i.insider.com/654d5b6f3cc84b4dfaffcb5e?width=1200&format=jpeg"),
                      ZonedDateTime.parse("2023-11-10T13:43:28Z"),
                      Some(
                        "Malte Mueller/Getty Images\r\n<ul>\n<li>This post originally appeared in the Insider Today newsletter.</li>\n<li>You can sign up for Insider's daily newsletter here.</li>\n</ul>Happy Friday! A bit of insp… [+7494 chars]",
                      ),
                    ).toNews,
                  ),
                ),
              ),
            ),
            mock[RetryingNewsClient[IO]],
          )
          .get(UUID.fromString("93e9c52a-6a88-11ee-8c99-0242ac120002"))
          .asserting(
            _ shouldEqual Some(
              NewsResponse(
                UUID.fromString("93e9c52a-6a88-11ee-8c99-0242ac120002"),
                Some("business-insider"),
                "business-insider",
                Some("Dan DeFrancesco"),
                "Bitcoin is back (sort of)",
                Some(
                  "A recent surge in bitcoin's price is the latest win for what has quietly been a strong year for crypto.",
                ),
                "https://www.businessinsider.com/news-today-november-10-bitcoin-etf-market-ether-crypto-2023-11",
                Some("https://i.insider.com/654d5b6f3cc84b4dfaffcb5e?width=1200&format=jpeg"),
                ZonedDateTime.parse("2023-11-10T13:43:28Z"),
                Some(
                  "Malte Mueller/Getty Images\r\n<ul>\n<li>This post originally appeared in the Insider Today newsletter.</li>\n<li>You can sign up for Insider's daily newsletter here.</li>\n</ul>Happy Friday! A bit of insp… [+7494 chars]",
                ),
              ),
            ),
          )
      }

      "return none" in {
        NewsService
          .make[IO](
            mock[NewsRepository[IO]].tap(repo =>
              when(repo.get(UUID.fromString("93e9c52a-6a88-11ee-8c99-0242ac120002")))
                .thenReturn(IO(None)),
            ),
            mock[RetryingNewsClient[IO]],
          )
          .get(UUID.fromString("93e9c52a-6a88-11ee-8c99-0242ac120002"))
          .asserting(_ shouldEqual None)
      }
    }

    "getByKeyWord" - {
      "return news response" in {
        NewsService
          .make[IO](
            mock[NewsRepository[IO]].tap(repo =>
              when(repo.getByKeyWord("Insider")).thenReturn(
                IO(
                  List(
                    NewsResponse(
                      UUID.fromString("93e9c52a-6a88-11ee-8c99-0242ac120002"),
                      Some("business-insider"),
                      "business-insider",
                      Some("Dan DeFrancesco"),
                      "Bitcoin is back (sort of)",
                      Some(
                        "A recent surge in bitcoin's price is the latest win for what has quietly been a strong year for crypto.",
                      ),
                      "https://www.businessinsider.com/news-today-november-10-bitcoin-etf-market-ether-crypto-2023-11",
                      Some("https://i.insider.com/654d5b6f3cc84b4dfaffcb5e?width=1200&format=jpeg"),
                      ZonedDateTime.parse("2023-11-10T13:43:28Z"),
                      Some(
                        "Malte Mueller/Getty Images\r\n<ul>\n<li>This post originally appeared in the Insider Today newsletter.</li>\n<li>You can sign up for Insider's daily newsletter here.</li>\n</ul>Happy Friday! A bit of insp… [+7494 chars]",
                      ),
                    ).toNews,
                  ),
                ),
              ),
            ),
            mock[RetryingNewsClient[IO]],
          )
          .getByKeyWordFromDB("Insider")
          .asserting(
            _ shouldEqual List(
              NewsResponse(
                UUID.fromString("93e9c52a-6a88-11ee-8c99-0242ac120002"),
                Some("business-insider"),
                "business-insider",
                Some("Dan DeFrancesco"),
                "Bitcoin is back (sort of)",
                Some(
                  "A recent surge in bitcoin's price is the latest win for what has quietly been a strong year for crypto.",
                ),
                "https://www.businessinsider.com/news-today-november-10-bitcoin-etf-market-ether-crypto-2023-11",
                Some("https://i.insider.com/654d5b6f3cc84b4dfaffcb5e?width=1200&format=jpeg"),
                ZonedDateTime.parse("2023-11-10T13:43:28Z"),
                Some(
                  "Malte Mueller/Getty Images\r\n<ul>\n<li>This post originally appeared in the Insider Today newsletter.</li>\n<li>You can sign up for Insider's daily newsletter here.</li>\n</ul>Happy Friday! A bit of insp… [+7494 chars]",
                ),
              ),
            ),
          )
      }

      "return none" in {
        NewsService
          .make[IO](
            mock[NewsRepository[IO]].tap(repo =>
              when(repo.getByKeyWord("Insider")).thenReturn(IO(List.empty)),
            ),
            mock[RetryingNewsClient[IO]],
          )
          .getByKeyWordFromDB("Insider")
          .asserting(_ shouldEqual List.empty)
      }
    }

    "listByDate" - {
      "return news response" in {
        NewsService
          .make[IO](
            mock[NewsRepository[IO]].tap(repo =>
              when(
                repo.listByDate(
                  LocalDate.parse("2023-12-11").atStartOfDay(ZoneId.systemDefault()),
                  LocalDate.parse("2023-12-12").atStartOfDay(ZoneId.systemDefault()),
                ),
              ).thenReturn(
                IO(
                  List(
                    NewsResponse(
                      UUID.fromString("93e9c52a-6a88-11ee-8c99-0242ac120002"),
                      Some("business-insider"),
                      "business-insider",
                      Some("Dan DeFrancesco"),
                      "Bitcoin is back (sort of)",
                      Some(
                        "A recent surge in bitcoin's price is the latest win for what has quietly been a strong year for crypto.",
                      ),
                      "https://www.businessinsider.com/news-today-november-10-bitcoin-etf-market-ether-crypto-2023-11",
                      Some("https://i.insider.com/654d5b6f3cc84b4dfaffcb5e?width=1200&format=jpeg"),
                      ZonedDateTime.parse("2023-11-10T13:43:28Z"),
                      Some(
                        "Malte Mueller/Getty Images\r\n<ul>\n<li>This post originally appeared in the Insider Today newsletter.</li>\n<li>You can sign up for Insider's daily newsletter here.</li>\n</ul>Happy Friday! A bit of insp… [+7494 chars]",
                      ),
                    ).toNews,
                  ),
                ),
              ),
            ),
            mock[RetryingNewsClient[IO]],
          )
          .listByDate(
            LocalDate.parse("2023-12-11").atStartOfDay(ZoneId.systemDefault()),
            LocalDate.parse("2023-12-12").atStartOfDay(ZoneId.systemDefault()),
          )
          .asserting(
            _ shouldEqual List(
              NewsResponse(
                UUID.fromString("93e9c52a-6a88-11ee-8c99-0242ac120002"),
                Some("business-insider"),
                "business-insider",
                Some("Dan DeFrancesco"),
                "Bitcoin is back (sort of)",
                Some(
                  "A recent surge in bitcoin's price is the latest win for what has quietly been a strong year for crypto.",
                ),
                "https://www.businessinsider.com/news-today-november-10-bitcoin-etf-market-ether-crypto-2023-11",
                Some("https://i.insider.com/654d5b6f3cc84b4dfaffcb5e?width=1200&format=jpeg"),
                ZonedDateTime.parse("2023-11-10T13:43:28Z"),
                Some(
                  "Malte Mueller/Getty Images\r\n<ul>\n<li>This post originally appeared in the Insider Today newsletter.</li>\n<li>You can sign up for Insider's daily newsletter here.</li>\n</ul>Happy Friday! A bit of insp… [+7494 chars]",
                ),
              ),
            ),
          )
      }

      "return none" in {
        NewsService
          .make[IO](
            mock[NewsRepository[IO]].tap(repo =>
              when(
                repo.listByDate(
                  LocalDate.parse("2023-12-11").atStartOfDay(ZoneId.systemDefault()),
                  LocalDate.parse("2023-12-12").atStartOfDay(ZoneId.systemDefault()),
                ),
              ).thenReturn(IO(List.empty)),
            ),
            mock[RetryingNewsClient[IO]],
          )
          .listByDate(
            LocalDate.parse("2023-12-11").atStartOfDay(ZoneId.systemDefault()),
            LocalDate.parse("2023-12-12").atStartOfDay(ZoneId.systemDefault()),
          )
          .asserting(_ shouldEqual List.empty)
      }
    }
  }
}
