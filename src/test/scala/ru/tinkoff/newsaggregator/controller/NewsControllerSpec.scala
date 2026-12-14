package ru.tinkoff.newsaggregator.controller

import cats.effect.IO
import cats.effect.testing.scalatest.AsyncIOSpec
import org.mockito.Mockito.when
import org.scalatest.EitherValues
import org.scalatest.freespec.AsyncFreeSpec
import org.scalatest.matchers.should.Matchers
import org.scalatestplus.mockito.MockitoSugar
import ru.tinkoff.newsaggregator.service._
import ru.tinkoff.newsaggregator.controller.news.ControllerErrors._
import ru.tinkoff.newsaggregator.controller.news.NewsController
import ru.tinkoff.newsaggregator.controller.news.examples.NewsAPIResponseExample.{
  errorAPIExample,
  notFoundAPIExample,
  okAPIExample,
}
import ru.tinkoff.newsaggregator.domain.news.News
import ru.tinkoff.newsaggregator.domain.news.NewsCategory.{Business, Technology}
import ru.tinkoff.newsaggregator.domain.news.request.CreateNewsRequest
import ru.tinkoff.newsaggregator.domain.news.response.NewsResponse
import ru.tinkoff.newsaggregator.domain.news.NewsCountry.ru
import sttp.client3.testing.SttpBackendStub
import sttp.client3.{UriContext, basicRequest}
import sttp.model.StatusCode
import sttp.model.StatusCode.{InternalServerError, NotFound, Ok, Unauthorized}
import sttp.tapir.integ.cats.effect.CatsMonadError
import sttp.tapir.model.UsernamePassword
import sttp.tapir.server.stub.TapirStubInterpreter
import tethys.JsonObjectWriter.lowPriorityWriter
import tethys.JsonWriterOps
import tethys.derivation.auto.jsonWriterMaterializer
import tethys.jackson.jacksonTokenWriterProducer

import java.time.{LocalDate, ZoneId, ZonedDateTime}
import java.util.UUID
import scala.util.chaining._

class NewsControllerSpec
    extends AsyncFreeSpec
    with AsyncIOSpec
    with EitherValues
    with Matchers
    with MockitoSugar {
  "db" - {
    "save" - {
      "return correct response" in {
        basicRequest
          .post(uri"http://localhost:8080/api/v1/db/save")
          .body(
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
            ).asJson,
          )
          .send(
            TapirStubInterpreter(SttpBackendStub(new CatsMonadError[IO]()))
              .whenServerEndpointRunLogic(
                NewsController
                  .make[IO](
                    mock[NewsService[IO]].tap(service =>
                      when(
                        service.create(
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
                      ).thenReturn(
                        IO(
                          News
                            .fromCreateNews(
                              UUID.fromString("93e9c52a-6a88-11ee-8c99-0242ac120002"),
                              CreateNewsRequest(
                                source_id = Some("business-insider"),
                                source_name = "business-insider",
                                author = Some("prosen@insider.com (Phil Rosen)"),
                                title =
                                  "We have no intention of selling': El Salvador's millennial president touts the country's bitcoin investment as the token soars",
                                description = Some(
                                  "Nayib Bukele said if El Salvador sold all its bitcoin at current prices, it would recover 100% of its investment and see a profit more than $3,600,000.",
                                ),
                                url = "https://markets.businessinsider.com/news/currencies/bitcoin-price-el-salvador-bukele-millennial-president-profits-crypto-btc-2023-12",
                                urlToImage = Some(
                                  "https://i.insider.com/656de75b58e7c0c29a29222b?width=1200&format=jpeg",
                                ),
                                publishedAt = ZonedDateTime.parse("2023-12-04T15:52:51Z"),
                                content = Some(
                                  "Bitcoin breached $42,000 on Monday for the first time in 20 months, and El Salvador's millennial president Nayib " +
                                    "Bukele took to X to tout his country's investment in the crypto amid the big gains. \\r\\n… [+1237 chars]",
                                ),
                              ),
                            )
                            .toResponse,
                        ),
                      ),
                    ),
                    mock[UserService[IO]],
                  )
                  .createNews,
              )
              .backend(),
          )
          .asserting { response =>
            response.code shouldBe Ok
            response.body.isRight shouldBe true
            response.body shouldBe Right(
              News
                .fromCreateNews(
                  UUID.fromString("93e9c52a-6a88-11ee-8c99-0242ac120002"),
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
                .toResponse
                .asJson,
            )
          }
      }
    }

    "getById" - {
      "return news with existing Id" in {
        basicRequest
          .get(uri"http://localhost:8080/api/v1/db/get/93e9c52a-6a88-11ee-8c99-0242ac120002")
          .send(
            TapirStubInterpreter(SttpBackendStub(new CatsMonadError[IO]()))
              .whenServerEndpointRunLogic(
                NewsController
                  .make[IO](
                    mock[NewsService[IO]].tap(service =>
                      when(service.get(UUID.fromString("93e9c52a-6a88-11ee-8c99-0242ac120002")))
                        .thenReturn(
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
                                Some(
                                  "https://i.insider.com/654d5b6f3cc84b4dfaffcb5e?width=1200&format=jpeg",
                                ),
                                ZonedDateTime.parse("2023-11-10T13:43:28Z"),
                                Some(
                                  "Malte Mueller/Getty Images\r\n<ul>\n<li>This post originally appeared in the Insider Today newsletter.</li>\n<li>You can sign up for Insider's daily newsletter here.</li>\n</ul>Happy Friday! A bit of insp… [+7494 chars]",
                                ),
                              ),
                            ),
                          ),
                        ),
                    ),
                    mock[UserService[IO]],
                  )
                  .getNewsById,
              )
              .backend(),
          )
          .asserting { response =>
            response.code shouldBe Ok
            response.body.isRight shouldBe true
            response.body shouldBe Right(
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
              ).asJson,
            )
          }
      }

      "return none because Id doesn't exist" in {
        basicRequest
          .get(uri"http://localhost:8080/api/v1/db/get/93e9c52a-6a88-11ee-8c99-0242ac120002")
          .send(
            TapirStubInterpreter(SttpBackendStub(new CatsMonadError[IO]()))
              .whenServerEndpointRunLogic(
                NewsController
                  .make[IO](
                    mock[NewsService[IO]].tap(service =>
                      when(service.get(UUID.fromString("93e9c52a-6a88-11ee-8c99-0242ac120002")))
                        .thenReturn(IO(None)),
                    ),
                    mock[UserService[IO]],
                  )
                  .getNewsById,
              )
              .backend(),
          )
          .asserting { response =>
            response.code shouldBe NotFound
            response.body.isLeft shouldBe true
            response.body shouldBe Left(resourceNotFoundGet.asJson)
          }
      }
    }

    "deleteById" - {
      "delete news with existing Id" in {
        basicRequest
          .delete(uri"http://localhost:8080/api/v1/db/delete/3e89a792-95d2-11ee-b9d1-0242ac120002")
          .send(
            TapirStubInterpreter(SttpBackendStub(new CatsMonadError[IO]()))
              .whenServerEndpointRunLogic(
                NewsController
                  .make[IO](
                    mock[NewsService[IO]].tap(service =>
                      when(service.delete(UUID.fromString("3e89a792-95d2-11ee-b9d1-0242ac120002")))
                        .thenReturn(
                          IO(
                            Some(
                              NewsResponse(
                                UUID.fromString("3e89a792-95d2-11ee-b9d1-0242ac120002"),
                                Some("engadget"),
                                "Engadget",
                                Some("Mat Smith"),
                                "The Morning After: Google’s Gemini is the company’s answer to ChatGPT",
                                Some(
                                  "Google officially introduced its most capable large language model to date, Gemini. CEO Sundar Pichai said it’s the first of “a new generation of AI models, inspired by the way people understand and interact with the world.” Of course, it’s all very complex, …",
                                ),
                                "https://www.engadget.com/the-morning-after-googles-gemini-is-the-companys-answer-to-chatgpt-121531424.html",
                                Some(
                                  "https://s.yimg.com/os/creatr-uploaded-images/2023-12/0a0832d0-94f2-11ee-befb-57b42f3ce0d7",
                                ),
                                ZonedDateTime.parse("2023-12-07T12:15:31Z"),
                                Some(
                                  "Google officially introduced its most capable large language model to date, Gemini. CEO Sundar Pichai said its the first of a new generation of AI models, inspired by the way people understand and in… [+4342 chars]",
                                ),
                              ),
                            ),
                          ),
                        ),
                    ),
                    mock[UserService[IO]],
                  )
                  .deleteNews,
              )
              .backend(),
          )
          .asserting { response =>
            response.code shouldBe Ok
            response.body.isRight shouldBe true
            response.body shouldBe Right(
              NewsResponse(
                UUID.fromString("3e89a792-95d2-11ee-b9d1-0242ac120002"),
                Some("engadget"),
                "Engadget",
                Some("Mat Smith"),
                "The Morning After: Google’s Gemini is the company’s answer to ChatGPT",
                Some(
                  "Google officially introduced its most capable large language model to date, Gemini. CEO Sundar Pichai said it’s the first of “a new generation of AI models, inspired by the way people understand and interact with the world.” Of course, it’s all very complex, …",
                ),
                "https://www.engadget.com/the-morning-after-googles-gemini-is-the-companys-answer-to-chatgpt-121531424.html",
                Some(
                  "https://s.yimg.com/os/creatr-uploaded-images/2023-12/0a0832d0-94f2-11ee-befb-57b42f3ce0d7",
                ),
                ZonedDateTime.parse("2023-12-07T12:15:31Z"),
                Some(
                  "Google officially introduced its most capable large language model to date, Gemini. CEO Sundar Pichai said its the first of a new generation of AI models, inspired by the way people understand and in… [+4342 chars]",
                ),
              ).asJson,
            )
          }
      }

      "return error because Id doesn't exist" in {
        basicRequest
          .delete(uri"http://localhost:8080/api/v1/db/delete/3e89a792-95d2-11ee-b9d1-0242ac120002")
          .send(
            TapirStubInterpreter(SttpBackendStub(new CatsMonadError[IO]()))
              .whenServerEndpointRunLogic(
                NewsController
                  .make[IO](
                    mock[NewsService[IO]].tap(service =>
                      when(service.delete(UUID.fromString("3e89a792-95d2-11ee-b9d1-0242ac120002")))
                        .thenReturn(IO(None)),
                    ),
                    mock[UserService[IO]],
                  )
                  .deleteNews,
              )
              .backend(),
          )
          .asserting { response =>
            response.code shouldBe NotFound
            response.body.isLeft shouldBe true
            response.body shouldBe Left(resourceNotFoundDel.asJson)
          }
      }
    }

    "all" - {
      "return all existing news" in {
        basicRequest
          .get(uri"http://localhost:8080/api/v1/db/all")
          .send(
            TapirStubInterpreter(SttpBackendStub(new CatsMonadError[IO]()))
              .whenServerEndpointRunLogic(
                NewsController
                  .make[IO](
                    mock[NewsService[IO]].tap(service =>
                      when(service.list).thenReturn(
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
                              Some(
                                "https://i.insider.com/654d5b6f3cc84b4dfaffcb5e?width=1200&format=jpeg",
                              ),
                              ZonedDateTime.parse("2023-11-10T13:43:28Z"),
                              Some(
                                "Malte Mueller/Getty Images\r\n<ul>\n<li>This post originally appeared in the Insider Today newsletter.</li>\n<li>You can sign up for Insider's daily newsletter here.</li>\n</ul>Happy Friday! A bit of insp… [+7494 chars]",
                              ),
                            ),
                            NewsResponse(
                              UUID.fromString("3e89a792-95d2-11ee-b9d1-0242ac120002"),
                              Some("engadget"),
                              "Engadget",
                              Some("Mat Smith"),
                              "The Morning After: Google’s Gemini is the company’s answer to ChatGPT",
                              Some(
                                "Google officially introduced its most capable large language model to date, Gemini. CEO Sundar Pichai said it’s the first of “a new generation of AI models, inspired by the way people understand and interact with the world.” Of course, it’s all very complex, …",
                              ),
                              "https://www.engadget.com/the-morning-after-googles-gemini-is-the-companys-answer-to-chatgpt-121531424.html",
                              Some(
                                "https://s.yimg.com/os/creatr-uploaded-images/2023-12/0a0832d0-94f2-11ee-befb-57b42f3ce0d7",
                              ),
                              ZonedDateTime.parse("2023-12-07T12:15:31Z"),
                              Some(
                                "Google officially introduced its most capable large language model to date, Gemini. CEO Sundar Pichai said its the first of a new generation of AI models, inspired by the way people understand and in… [+4342 chars]",
                              ),
                            ),
                          ),
                        ),
                      ),
                    ),
                    mock[UserService[IO]],
                  )
                  .allNews,
              )
              .backend(),
          )
          .asserting { response =>
            response.code shouldBe Ok
            response.body.isRight shouldBe true
            response.body shouldBe Right(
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
                ),
                NewsResponse(
                  UUID.fromString("3e89a792-95d2-11ee-b9d1-0242ac120002"),
                  Some("engadget"),
                  "Engadget",
                  Some("Mat Smith"),
                  "The Morning After: Google’s Gemini is the company’s answer to ChatGPT",
                  Some(
                    "Google officially introduced its most capable large language model to date, Gemini. CEO Sundar Pichai said it’s the first of “a new generation of AI models, inspired by the way people understand and interact with the world.” Of course, it’s all very complex, …",
                  ),
                  "https://www.engadget.com/the-morning-after-googles-gemini-is-the-companys-answer-to-chatgpt-121531424.html",
                  Some(
                    "https://s.yimg.com/os/creatr-uploaded-images/2023-12/0a0832d0-94f2-11ee-befb-57b42f3ce0d7",
                  ),
                  ZonedDateTime.parse("2023-12-07T12:15:31Z"),
                  Some(
                    "Google officially introduced its most capable large language model to date, Gemini. CEO Sundar Pichai said its the first of a new generation of AI models, inspired by the way people understand and in… [+4342 chars]",
                  ),
                ),
              ).asJson,
            )
          }
      }

      "return error, because there isn't any existing news" in {
        basicRequest
          .get(uri"http://localhost:8080/api/v1/db/all")
          .send(
            TapirStubInterpreter(SttpBackendStub(new CatsMonadError[IO]()))
              .whenServerEndpointRunLogic(
                NewsController
                  .make[IO](
                    mock[NewsService[IO]]
                      .tap(service => when(service.list).thenReturn(IO(List.empty))),
                    mock[UserService[IO]],
                  )
                  .allNews,
              )
              .backend(),
          )
          .asserting { response =>
            response.code shouldBe NotFound
            response.body.isLeft shouldBe true
            response.body shouldBe Left(resourceNotFoundError.asJson)
          }
      }
    }

    "getByKeyWord" - {
      "return news with key word from db" in {
        basicRequest
          .get(uri"http://localhost:8080/api/v1/db/keyWord/Insider")
          .send(
            TapirStubInterpreter(SttpBackendStub(new CatsMonadError[IO]()))
              .whenServerEndpointRunLogic(
                NewsController
                  .make[IO](
                    mock[NewsService[IO]].tap(service =>
                      when(service.getByKeyWordFromDB("Insider")).thenReturn(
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
                              Some(
                                "https://i.insider.com/654d5b6f3cc84b4dfaffcb5e?width=1200&format=jpeg",
                              ),
                              ZonedDateTime.parse("2023-11-10T13:43:28Z"),
                              Some(
                                "Malte Mueller/Getty Images\r\n<ul>\n<li>This post originally appeared in the Insider Today newsletter.</li>\n<li>You can sign up for Insider's daily newsletter here.</li>\n</ul>Happy Friday! A bit of insp… [+7494 chars]",
                              ),
                            ),
                          ),
                        ),
                      ),
                    ),
                    mock[UserService[IO]],
                  )
                  .getByKeyWordFromDB,
              )
              .backend(),
          )
          .asserting { response =>
            response.code shouldBe Ok
            response.body.isRight shouldBe true
            response.body shouldBe Right(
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
                ),
              ).asJson,
            )
          }
      }

      "return error, because there isn't any existing news" in {
        basicRequest
          .get(uri"http://localhost:8080/api/v1/db/keyWord/Bitcoin")
          .send(
            TapirStubInterpreter(SttpBackendStub(new CatsMonadError[IO]()))
              .whenServerEndpointRunLogic(
                NewsController
                  .make[IO](
                    mock[NewsService[IO]].tap(service =>
                      when(service.getByKeyWordFromDB("Bitcoin")).thenReturn(IO(List.empty)),
                    ),
                    mock[UserService[IO]],
                  )
                  .getByKeyWordFromDB,
              )
              .backend(),
          )
          .asserting { response =>
            response.body.isLeft shouldBe true
            response.body.isLeft shouldBe true
            response.body shouldBe Left(resourceNotFoundByKeyWord.asJson)
          }
      }
    }

    "getByPublishedRange" - {
      "return news by date range from db" in {
        basicRequest
          .get(uri"http://localhost:8080/api/v1/db/dateRange/2023-11-10/2023-12-12")
          .send(
            TapirStubInterpreter(SttpBackendStub(new CatsMonadError[IO]()))
              .whenServerEndpointRunLogic(
                NewsController
                  .make[IO](
                    mock[NewsService[IO]].tap(service =>
                      when(
                        service.listByDate(
                          LocalDate.parse("2023-11-10").atStartOfDay(ZoneId.systemDefault()),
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
                              Some(
                                "https://i.insider.com/654d5b6f3cc84b4dfaffcb5e?width=1200&format=jpeg",
                              ),
                              ZonedDateTime.parse("2023-11-10T13:43:28Z"),
                              Some(
                                "Malte Mueller/Getty Images\r\n<ul>\n<li>This post originally appeared in the Insider Today newsletter.</li>\n<li>You can sign up for Insider's daily newsletter here.</li>\n</ul>Happy Friday! A bit of insp… [+7494 chars]",
                              ),
                            ),
                          ),
                        ),
                      ),
                    ),
                    mock[UserService[IO]],
                  )
                  .getNewsByPublishedRange,
              )
              .backend(),
          )
          .asserting { response =>
            response.code shouldBe Ok
            response.body.isRight shouldBe true
            response.body shouldBe Right(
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
                ),
              ).asJson,
            )
          }
      }

      "return error, because there isn't any news in data range" in {
        basicRequest
          .get(uri"http://localhost:8080/api/v1/db/dateRange/2023-11-10/2023-12-12")
          .send(
            TapirStubInterpreter(SttpBackendStub(new CatsMonadError[IO]()))
              .whenServerEndpointRunLogic(
                NewsController
                  .make[IO](
                    mock[NewsService[IO]].tap(service =>
                      when(
                        service.listByDate(
                          LocalDate.parse("2023-11-10").atStartOfDay(ZoneId.systemDefault()),
                          LocalDate.parse("2023-12-12").atStartOfDay(ZoneId.systemDefault()),
                        ),
                      ).thenReturn(IO(List.empty)),
                    ),
                    mock[UserService[IO]],
                  )
                  .getNewsByPublishedRange,
              )
              .backend(),
          )
          .asserting { response =>
            response.code shouldBe NotFound
            response.body.isLeft shouldBe true
            response.body shouldBe Left(
              Right(
                ResourceNotFound("Сохранённые новости в данном диапазоне не найдены"),
              ).asJson,
            )
          }
      }

      "return error, because start date after end date" in {
        basicRequest
          .get(uri"http://localhost:8080/api/v1/db/dateRange/2023-12-15/2023-12-12")
          .send(
            TapirStubInterpreter(SttpBackendStub(new CatsMonadError[IO]()))
              .whenServerEndpointRunLogic(
                NewsController
                  .make[IO](mock[NewsService[IO]], mock[UserService[IO]])
                  .getNewsByPublishedRange,
              )
              .backend(),
          )
          .asserting { response =>
            response.code shouldBe StatusCode(400)
            response.body.isLeft shouldBe true
            response.body shouldBe Left(
              Right(
                UserBadRequest("Начальная дата не может быть после конечной даты"),
              ).asJson,
            )
          }
      }
    }
  }

  "news-api" - {
    "getNewsByKeyWord" - {
      "return news with key word" in {
        basicRequest
          .headers(
            Map(
              "Authorization" -> s"Basic ${java.util.Base64.getEncoder
                .encodeToString("Admin:test".getBytes("UTF-8"))}",
            ),
          )
          .get(uri"http://localhost:8080/api/v1/news-api/keyWord/Insider")
          .send(
            TapirStubInterpreter(SttpBackendStub(new CatsMonadError[IO]()))
              .whenServerEndpointRunLogic(
                NewsController
                  .make[IO](
                    mock[NewsService[IO]].tap(service =>
                      when(service.getByKeyWord("Insider")).thenReturn(IO(Some(okAPIExample))),
                    ),
                    mock[UserService[IO]].tap(service =>
                      when(service.isExist(UsernamePassword("Admin", Some("test"))))
                        .thenReturn(IO(true)),
                    ),
                  )
                  .getNewsByKeyWord,
              )
              .backend(),
          )
          .asserting { response =>
            response.code shouldBe Ok
            response.body.isRight shouldBe true
            response.body shouldBe Right(okAPIExample.asJson)
          }
      }

      "return response with no results" in {
        basicRequest
          .headers(
            Map(
              "Authorization" -> s"Basic ${java.util.Base64.getEncoder
                .encodeToString("Admin:test".getBytes("UTF-8"))}",
            ),
          )
          .get(uri"http://localhost:8080/api/v1/news-api/keyWord/Insider")
          .send(
            TapirStubInterpreter(SttpBackendStub(new CatsMonadError[IO]()))
              .whenServerEndpointRunLogic(
                NewsController
                  .make[IO](
                    mock[NewsService[IO]].tap(service =>
                      when(service.getByKeyWord("Insider"))
                        .thenReturn(IO(Some(notFoundAPIExample))),
                    ),
                    mock[UserService[IO]].tap(service =>
                      when(service.isExist(UsernamePassword("Admin", Some("test"))))
                        .thenReturn(IO(true)),
                    ),
                  )
                  .getNewsByKeyWord,
              )
              .backend(),
          )
          .asserting { response =>
            response.code shouldEqual NotFound
            response.body.isLeft shouldBe true
            response.body shouldBe Left(
              Right(
                ResourceNotFound("Новости по ключевому слову Insider не были найдены"),
              ).asJson,
            )
          }
      }

      "return error because of internal server error" in {
        basicRequest
          .headers(
            Map(
              "Authorization" -> s"Basic ${java.util.Base64.getEncoder
                .encodeToString("Admin:test".getBytes("UTF-8"))}",
            ),
          )
          .get(uri"http://localhost:8080/api/v1/news-api/keyWord/Insider")
          .send(
            TapirStubInterpreter(SttpBackendStub(new CatsMonadError[IO]()))
              .whenServerEndpointRunLogic(
                NewsController
                  .make[IO](
                    mock[NewsService[IO]]
                      .tap(service => when(service.getByKeyWord("Insider")).thenReturn(IO(None))),
                    mock[UserService[IO]].tap(service =>
                      when(service.isExist(UsernamePassword("Admin", Some("test"))))
                        .thenReturn(IO(true)),
                    ),
                  )
                  .getNewsByKeyWord,
              )
              .backend(),
          )
          .asserting { response =>
            response.code shouldBe InternalServerError
            response.body.isLeft shouldBe true
            response.body shouldBe Left(
              Left(
                ServerError(
                  s"Проблема отправки запроса на внешний сервис:" +
                    s" убедитесь, что запрос отправляемый на News.org правильный",
                ),
              ).asJson,
            )
          }
      }

      "fail authentication" in {
        basicRequest
          .headers(
            Map(
              "Authorization" -> s"Basic ${java.util.Base64.getEncoder
                .encodeToString("Admin:test".getBytes("UTF-8"))}",
            ),
          )
          .get(uri"http://localhost:8080/api/v1/news-api/keyWord/Insider")
          .send(
            TapirStubInterpreter(SttpBackendStub(new CatsMonadError[IO]()))
              .whenServerEndpointRunLogic(
                NewsController
                  .make[IO](
                    mock[NewsService[IO]],
                    mock[UserService[IO]].tap(service =>
                      when(service.isExist(UsernamePassword("Admin", Some("test"))))
                        .thenReturn(IO(false)),
                    ),
                  )
                  .getNewsByKeyWord,
              )
              .backend(),
          )
          .asserting { response =>
            response.code shouldBe Unauthorized
            response.body.isLeft shouldBe true
            response.body shouldBe Left(
              Right(
                AuthorizationFail(s"Проблема авторизации"),
              ).asJson,
            )
          }
      }
    }

    "getHeadlinesByCategory" - {
      "return news by category" in {
        basicRequest
          .get(uri"http://localhost:8080/api/v1/news-api/category/$Business")
          .send(
            TapirStubInterpreter(SttpBackendStub(new CatsMonadError[IO]()))
              .whenServerEndpointRunLogic(
                NewsController
                  .make[IO](
                    mock[NewsService[IO]].tap(service =>
                      when(service.getHeadlinesByCategory(Business))
                        .thenReturn(IO(Some(okAPIExample))),
                    ),
                    mock[UserService[IO]],
                  )
                  .getHeadlinesByCategory,
              )
              .backend(),
          )
          .asserting { response =>
            response.code shouldBe Ok
            response.body.isRight shouldBe true
            response.body shouldBe Right(okAPIExample.asJson)
          }
      }

      "handel internal server error" in {
        basicRequest
          .get(uri"http://localhost:8080/api/v1/news-api/category/$Technology")
          .send(
            TapirStubInterpreter(SttpBackendStub(new CatsMonadError[IO]()))
              .whenServerEndpointRunLogic(
                NewsController
                  .make[IO](
                    mock[NewsService[IO]].tap(service =>
                      when(service.getHeadlinesByCategory(Technology)).thenReturn(IO(None)),
                    ),
                    mock[UserService[IO]],
                  )
                  .getHeadlinesByCategory,
              )
              .backend(),
          )
          .asserting { response =>
            response.code shouldEqual InternalServerError
            response.body.isLeft shouldBe true
            response.body shouldBe Left(
              Left(
                ServerError(
                  s"Проблема отправки запроса на внешний сервис:" +
                    s" убедитесь, что запрос отправляемый на News.org правильный",
                ),
              ).asJson,
            )
          }
      }

      "handel internal api error" in {
        basicRequest
          .get(uri"http://localhost:8080/api/v1/news-api/category/$Technology")
          .send(
            TapirStubInterpreter(SttpBackendStub(new CatsMonadError[IO]()))
              .whenServerEndpointRunLogic(
                NewsController
                  .make[IO](
                    mock[NewsService[IO]].tap(service =>
                      when(service.getHeadlinesByCategory(Technology))
                        .thenReturn(IO(Some(errorAPIExample))),
                    ),
                    mock[UserService[IO]],
                  )
                  .getHeadlinesByCategory,
              )
              .backend(),
          )
          .asserting { response =>
            response.code shouldEqual InternalServerError
            response.body.isLeft shouldBe true
            response.body shouldBe Left(
              Left(ServerError(s"Ошибка на стороне внешнего сервиса")).asJson,
            )
          }
      }
    }

    "getHeadlinesByCountry" - {
      "return news by country" in {
        basicRequest
          .get(uri"http://localhost:8080/api/v1/news-api/country/$ru")
          .send(
            TapirStubInterpreter(SttpBackendStub(new CatsMonadError[IO]()))
              .whenServerEndpointRunLogic(
                NewsController
                  .make[IO](
                    mock[NewsService[IO]].tap(service =>
                      when(service.getHeadlinesByCountry(ru)).thenReturn(IO(Some(okAPIExample))),
                    ),
                    mock[UserService[IO]],
                  )
                  .getHeadlinesByCountry,
              )
              .backend(),
          )
          .asserting { response =>
            response.code shouldBe Ok
            response.body.isRight shouldBe true
            response.body shouldBe Right(okAPIExample.asJson)
          }
      }

      "handel internal server error" in {
        basicRequest
          .get(uri"http://localhost:8080/api/v1/news-api/country/$ru")
          .send(
            TapirStubInterpreter(SttpBackendStub(new CatsMonadError[IO]()))
              .whenServerEndpointRunLogic(
                NewsController
                  .make[IO](
                    mock[NewsService[IO]]
                      .tap(service => when(service.getHeadlinesByCountry(ru)).thenReturn(IO(None))),
                    mock[UserService[IO]],
                  )
                  .getHeadlinesByCountry,
              )
              .backend(),
          )
          .asserting { response =>
            response.code shouldEqual InternalServerError
            response.body.isLeft shouldBe true
            response.body shouldBe Left(
              Left(
                ServerError(
                  s"Проблема отправки запроса на внешний сервис:" +
                    s" убедитесь, что запрос отправляемый на News.org правильный",
                ),
              ).asJson,
            )
          }
      }

      "handel internal api error" in {
        basicRequest
          .get(uri"http://localhost:8080/api/v1/news-api/country/$ru")
          .send(
            TapirStubInterpreter(SttpBackendStub(new CatsMonadError[IO]()))
              .whenServerEndpointRunLogic(
                NewsController
                  .make[IO](
                    mock[NewsService[IO]].tap(service =>
                      when(service.getHeadlinesByCountry(ru))
                        .thenReturn(IO(Some(errorAPIExample))),
                    ),
                    mock[UserService[IO]],
                  )
                  .getHeadlinesByCountry,
              )
              .backend(),
          )
          .asserting { response =>
            response.code shouldEqual InternalServerError
            response.body.isLeft shouldBe true
            response.body shouldBe Left(
              Left(ServerError(s"Ошибка на стороне внешнего сервиса")).asJson,
            )
          }
      }
    }
  }
}
