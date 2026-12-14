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
        val mockNewsRepo = mock[NewsRepository[IO]]
        val mockNewsClient = mock[RetryingNewsClient[IO]]

        val service = NewsService.make[IO](mockNewsRepo, mockNewsClient)
        val keyWord = "Insider"
        val expected = Some(okAPIExample)

        when(mockNewsClient.getByKeyWord(keyWord)).thenReturn(IO(expected))

        val result = service.getByKeyWord(keyWord)

        result.asserting(_ shouldEqual expected)
      }

      "return None of API Response" in {
        val mockNewsRepo = mock[NewsRepository[IO]]
        val mockNewsClient = mock[RetryingNewsClient[IO]]

        val service = NewsService.make[IO](mockNewsRepo, mockNewsClient)
        val keyWord = "Insider"
        val expected = None

        when(mockNewsClient.getByKeyWord(keyWord)).thenReturn(IO(expected))

        val result = service.getByKeyWord(keyWord)

        result.asserting(_ shouldEqual expected)
      }
    }

    "getHeadlinesByCategory" - {
      "return correct some news API Response" in {
        val mockNewsRepo = mock[NewsRepository[IO]]
        val mockNewsClient = mock[RetryingNewsClient[IO]]

        val service = NewsService.make[IO](mockNewsRepo, mockNewsClient)
        val category = Science
        val expected = Some(okAPIExample)

        when(mockNewsClient.getHeadlinesByCategory(category)).thenReturn(IO(expected))

        val result = service.getHeadlinesByCategory(category)

        result.asserting(_ shouldEqual expected)
      }

      "return None of API Response" in {
        val mockNewsRepo = mock[NewsRepository[IO]]
        val mockNewsClient = mock[RetryingNewsClient[IO]]

        val service = NewsService.make[IO](mockNewsRepo, mockNewsClient)
        val category = Science
        val expected = None

        when(mockNewsClient.getHeadlinesByCategory(category)).thenReturn(IO(expected))

        val result = service.getHeadlinesByCategory(category)

        result.asserting(_ shouldEqual expected)
      }
    }

    "getHeadlinesByCountry" - {
      "return correct some news API Response" in {
        val mockNewsRepo = mock[NewsRepository[IO]]
        val mockNewsClient = mock[RetryingNewsClient[IO]]

        val service = NewsService.make[IO](mockNewsRepo, mockNewsClient)
        val country = us
        val expected = Some(okAPIExample)

        when(mockNewsClient.getHeadlinesByCountry(country)).thenReturn(IO(expected))

        val result = service.getHeadlinesByCountry(country)

        result.asserting(_ shouldEqual expected)
      }

      "return None of API Response" in {
        val mockNewsRepo = mock[NewsRepository[IO]]
        val mockNewsClient = mock[RetryingNewsClient[IO]]

        val service = NewsService.make[IO](mockNewsRepo, mockNewsClient)
        val country = de
        val expected = None

        when(mockNewsClient.getHeadlinesByCountry(country)).thenReturn(IO(expected))

        val result = service.getHeadlinesByCountry(country)

        result.asserting(_ shouldEqual expected)
      }
    }
  }

  "db" - {

    val newsId: UUID = UUID.fromString("93e9c52a-6a88-11ee-8c99-0242ac120002")

    val creationRequest: CreateNewsRequest = CreateNewsRequest(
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

    val testGetByIdExample: NewsResponse = NewsResponse(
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

    "create" - {
      "return news response" in {
        val mockNewsRepo = mock[NewsRepository[IO]]
        val mockNewsClient = mock[RetryingNewsClient[IO]]
        implicit val uuidGen: UUIDGen[IO] = mock[UUIDGen[IO]] // works only in mock
        val id = UUID.randomUUID()

        when(uuidGen.randomUUID).thenReturn(IO.pure(id))

        val service = NewsService.make[IO](mockNewsRepo, mockNewsClient)
        val request = creationRequest
        val news = News.fromCreateNews(id, request)

        when(mockNewsRepo.create(news)).thenReturn(IO(1L))

        val result = service.create(creationRequest)

        result.asserting(_ shouldEqual news.toResponse)
      }
    }

    "get" - {
      "return news response" in {
        val mockNewsRepo = mock[NewsRepository[IO]]
        val mockNewsClient = mock[RetryingNewsClient[IO]]

        val service = NewsService.make[IO](mockNewsRepo, mockNewsClient)

        when(mockNewsRepo.get(newsId)).thenReturn(IO(Some(testGetByIdExample.toNews)))

        val result = service.get(newsId)

        result.asserting(_ shouldEqual Some(testGetByIdExample))
      }

      "return none" in {
        val mockNewsRepo = mock[NewsRepository[IO]]
        val mockNewsClient = mock[RetryingNewsClient[IO]]

        val service = NewsService.make[IO](mockNewsRepo, mockNewsClient)

        when(mockNewsRepo.get(newsId)).thenReturn(IO(None))

        val result = service.get(newsId)

        result.asserting(_ shouldEqual None)
      }
    }

    "getByKeyWord" - {
      "return news response" in {
        val mockNewsRepo = mock[NewsRepository[IO]]
        val mockNewsClient = mock[RetryingNewsClient[IO]]

        val service = NewsService.make[IO](mockNewsRepo, mockNewsClient)

        val keyWord = "Insider"

        when(mockNewsRepo.getByKeyWord(keyWord)).thenReturn(IO(List(testGetByIdExample.toNews)))

        val result = service.getByKeyWordFromDB(keyWord)

        result.asserting(_ shouldEqual List(testGetByIdExample))
      }

      "return none" in {
        val mockNewsRepo = mock[NewsRepository[IO]]
        val mockNewsClient = mock[RetryingNewsClient[IO]]

        val service = NewsService.make[IO](mockNewsRepo, mockNewsClient)

        val keyWord = "Insider"

        when(mockNewsRepo.getByKeyWord(keyWord)).thenReturn(IO(List.empty))

        val result = service.getByKeyWordFromDB(keyWord)

        result.asserting(_ shouldEqual List.empty)
      }
    }

    "listByDate" - {
      val start = LocalDate.parse("2023-12-11").atStartOfDay(ZoneId.systemDefault())
      val end = LocalDate.parse("2023-12-12").atStartOfDay(ZoneId.systemDefault())
      val mockNewsRepo = mock[NewsRepository[IO]]
      val mockNewsClient = mock[RetryingNewsClient[IO]]

      val service = NewsService.make[IO](mockNewsRepo, mockNewsClient)

      "return news response" in {
        when(mockNewsRepo.listByDate(start, end)).thenReturn(IO(List(testGetByIdExample.toNews)))
        val result = service.listByDate(start, end)

        result.asserting(_ shouldEqual List(testGetByIdExample))
      }

      "return none" in {
        when(mockNewsRepo.listByDate(start, end)).thenReturn(IO(List.empty))

        val result = service.listByDate(start, end)

        result.asserting(_ shouldEqual List.empty)
      }
    }

  }
}
