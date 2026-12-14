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

class NewsServiceSpec
    extends AsyncFreeSpec
    with EitherValues
    with Matchers
    with MockitoSugar
    with AsyncIOSpec {

  "news-api" - {
    "getByKeyWord" - {
      "return correct some news API Response" in {
        for {
          _ <- IO.unit
          mockNewsRepo = mock[NewsRepository[IO]]
          mockNewsClient = mock[RetryingNewsClient[IO]]
          service = NewsService.make[IO](mockNewsRepo, mockNewsClient)
          keyWord = "Insider"
          expected = Some(okAPIExample)
          _ = when(mockNewsClient.getByKeyWord(keyWord)).thenReturn(IO(expected))
          result = service.getByKeyWord(keyWord)
          assertion <- result.asserting(_ shouldEqual expected)
        } yield assertion
      }

      "return None of API Response" in {
        for {
          _ <- IO.unit
          mockNewsRepo = mock[NewsRepository[IO]]
          mockNewsClient = mock[RetryingNewsClient[IO]]
          service = NewsService.make[IO](mockNewsRepo, mockNewsClient)
          keyWord = "Insider"
          expected = None
          _ = when(mockNewsClient.getByKeyWord(keyWord)).thenReturn(IO(expected))
          result = service.getByKeyWord(keyWord)
          assertion <- result.asserting(_ shouldEqual expected)
        } yield assertion
      }
    }

    "getHeadlinesByCategory" - {
      "return correct some news API Response" in {
        for {
          _ <- IO.unit
          mockNewsRepo = mock[NewsRepository[IO]]
          mockNewsClient = mock[RetryingNewsClient[IO]]
          service = NewsService.make[IO](mockNewsRepo, mockNewsClient)
          category = Science
          expected = Some(okAPIExample)
          _ = when(mockNewsClient.getHeadlinesByCategory(category)).thenReturn(IO(expected))
          result = service.getHeadlinesByCategory(category)
          assertion <- result.asserting(_ shouldEqual expected)
        } yield assertion
      }

      "return None of API Response" in {
        for {
          _ <- IO.unit
          mockNewsRepo = mock[NewsRepository[IO]]
          mockNewsClient = mock[RetryingNewsClient[IO]]
          service = NewsService.make[IO](mockNewsRepo, mockNewsClient)
          category = Science
          expected = None
          _ = when(mockNewsClient.getHeadlinesByCategory(category)).thenReturn(IO(expected))
          result = service.getHeadlinesByCategory(category)
          assertion <- result.asserting(_ shouldEqual expected)
        } yield assertion
      }
    }

    "getHeadlinesByCountry" - {
      "return correct some news API Response" in {
        for {
          _ <- IO.unit
          mockNewsRepo = mock[NewsRepository[IO]]
          mockNewsClient = mock[RetryingNewsClient[IO]]
          service = NewsService.make[IO](mockNewsRepo, mockNewsClient)
          country = us
          expected = Some(okAPIExample)
          _ = when(mockNewsClient.getHeadlinesByCountry(country)).thenReturn(IO(expected))
          result = service.getHeadlinesByCountry(country)
          assertion <- result.asserting(_ shouldEqual expected)
        } yield assertion
      }

      "return None of API Response" in {
        for {
          _ <- IO.unit
          mockNewsRepo = mock[NewsRepository[IO]]
          mockNewsClient = mock[RetryingNewsClient[IO]]
          service = NewsService.make[IO](mockNewsRepo, mockNewsClient)
          country = de
          expected = None
          _ = when(mockNewsClient.getHeadlinesByCountry(country)).thenReturn(IO(expected))
          result = service.getHeadlinesByCountry(country)
          assertion <- result.asserting(_ shouldEqual expected)
        } yield assertion
      }
    }
  }

  "db" - {
    (for {
      _ <- Option(())
      newsId = UUID.fromString("93e9c52a-6a88-11ee-8c99-0242ac120002")
      creationRequest = CreateNewsRequest(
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
        urlToImage = Some("https://i.insider.com/656de75b58e7c0c29a29222b?width=1200&format=jpeg"),
        publishedAt = ZonedDateTime.parse("2023-12-04T15:52:51Z"),
        content = Some(
          "Bitcoin breached $42,000 on Monday for the first time in 20 months, and El Salvador's millennial president Nayib " +
            "Bukele took to X to tout his country's investment in the crypto amid the big gains. \\r\\n… [+1237 chars]",
        ),
      )
      testGetByIdExample = NewsResponse(
        newsId,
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
      )
    } yield {

      "create" - {
        "return news response" in {
          for {
            _ <- IO.unit
            mockNewsRepo = mock[NewsRepository[IO]]
            mockNewsClient = mock[RetryingNewsClient[IO]]
            uuidGen = mock[UUIDGen[IO]]
            id = UUID.randomUUID()
            _ = when(uuidGen.randomUUID).thenReturn(IO.pure(id))
            service = NewsService.make[IO](mockNewsRepo, mockNewsClient)(
              uuidGen,
              implicitly[cats.FlatMap[IO]],
            )
            news = News.fromCreateNews(id, creationRequest)
            _ = when(mockNewsRepo.create(news)).thenReturn(IO(1L))
            result = service.create(creationRequest)
            assertion <- result.asserting(_ shouldEqual news.toResponse)
          } yield assertion
        }
      }

      "get" - {
        "return news response" in {
          for {
            _ <- IO.unit
            mockNewsRepo = mock[NewsRepository[IO]]
            mockNewsClient = mock[RetryingNewsClient[IO]]
            service = NewsService.make[IO](mockNewsRepo, mockNewsClient)
            _ = when(mockNewsRepo.get(newsId)).thenReturn(IO(Some(testGetByIdExample.toNews)))
            result = service.get(newsId)
            assertion <- result.asserting(_ shouldEqual Some(testGetByIdExample))
          } yield assertion
        }

        "return none" in {
          for {
            _ <- IO.unit
            mockNewsRepo = mock[NewsRepository[IO]]
            mockNewsClient = mock[RetryingNewsClient[IO]]
            service = NewsService.make[IO](mockNewsRepo, mockNewsClient)
            _ = when(mockNewsRepo.get(newsId)).thenReturn(IO(None))
            result = service.get(newsId)
            assertion <- result.asserting(_ shouldEqual None)
          } yield assertion
        }
      }

      "getByKeyWord" - {
        "return news response" in {
          for {
            _ <- IO.unit
            mockNewsRepo = mock[NewsRepository[IO]]
            mockNewsClient = mock[RetryingNewsClient[IO]]
            service = NewsService.make[IO](mockNewsRepo, mockNewsClient)
            keyWord = "Insider"
            _ = when(mockNewsRepo.getByKeyWord(keyWord)).thenReturn(
              IO(List(testGetByIdExample.toNews)),
            )
            result = service.getByKeyWordFromDB(keyWord)
            assertion <- result.asserting(_ shouldEqual List(testGetByIdExample))
          } yield assertion
        }

        "return none" in {
          for {
            _ <- IO.unit
            mockNewsRepo = mock[NewsRepository[IO]]
            mockNewsClient = mock[RetryingNewsClient[IO]]
            service = NewsService.make[IO](mockNewsRepo, mockNewsClient)
            keyWord = "Insider"
            _ = when(mockNewsRepo.getByKeyWord(keyWord)).thenReturn(IO(List.empty))
            result = service.getByKeyWordFromDB(keyWord)
            assertion <- result.asserting(_ shouldEqual List.empty)
          } yield assertion
        }
      }

      "listByDate" - {
        (for {
          _ <- Option(())
          start = LocalDate.parse("2023-12-11").atStartOfDay(ZoneId.systemDefault())
          end = LocalDate.parse("2023-12-12").atStartOfDay(ZoneId.systemDefault())
          mockNewsRepo = mock[NewsRepository[IO]]
          mockNewsClient = mock[RetryingNewsClient[IO]]
          service = NewsService.make[IO](mockNewsRepo, mockNewsClient)
        } yield {
          "return news response" in {
            for {
              _ <- IO.unit
              _ = when(mockNewsRepo.listByDate(start, end)).thenReturn(
                IO(List(testGetByIdExample.toNews)),
              )
              result = service.listByDate(start, end)
              assertion <- result.asserting(_ shouldEqual List(testGetByIdExample))
            } yield assertion
          }

          "return none" in {
            for {
              _ <- IO.unit
              _ = when(mockNewsRepo.listByDate(start, end)).thenReturn(IO(List.empty))
              result = service.listByDate(start, end)
              assertion <- result.asserting(_ shouldEqual List.empty)
            } yield assertion
          }
        }).get
      }
    }).get
  }
}
