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

class NewsControllerSpec
    extends AsyncFreeSpec
    with AsyncIOSpec
    with EitherValues
    with Matchers
    with MockitoSugar {
  "db" - {
    (for {
      _ <- Option(())
      newsId = UUID.fromString("93e9c52a-6a88-11ee-8c99-0242ac120002")
      newsId2 = UUID.fromString("3e89a792-95d2-11ee-b9d1-0242ac120002")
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
      testDeleteByIdExample = NewsResponse(
        newsId2,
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
      )
      testAllExample = List(testGetByIdExample, testDeleteByIdExample)
      testGetByKeyWordExample = NewsResponse(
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

      "save" - {
        (for {
          _ <- Option(())
          mockService = mock[NewsService[IO]]
          mockUserService = mock[UserService[IO]]
          backendStub = TapirStubInterpreter(SttpBackendStub(new CatsMonadError[IO]()))
            .whenServerEndpointRunLogic(
              NewsController.make[IO](mockService, mockUserService).createNews,
            )
            .backend()
        } yield "return correct response" in {
          for {
            _ <- IO.unit
            expectedResponse = News.fromCreateNews(newsId, creationRequest).toResponse
            _ = when(mockService.create(creationRequest)).thenReturn(IO(expectedResponse))
            response = basicRequest
              .post(uri"http://localhost:8080/api/v1/db/save")
              .body(creationRequest.asJson)
              .send(backendStub)
            _ <- response.asserting(_.code shouldBe Ok)
            _ <- response.asserting(_.body.isRight shouldBe true)
            _ <- response.asserting(_.body shouldBe Right(expectedResponse.asJson))
          } yield ()
        }).get
      }

      "getById" - {
        (for {
          _ <- Option(())
          mockService = mock[NewsService[IO]]
          mockUserService = mock[UserService[IO]]
          backendStub = TapirStubInterpreter(SttpBackendStub(new CatsMonadError[IO]()))
            .whenServerEndpointRunLogic(
              NewsController.make[IO](mockService, mockUserService).getNewsById,
            )
            .backend()
        } yield {
          "return news with existing Id" in {
            for {
              _ <- IO.unit
              _ = when(mockService.get(newsId)).thenReturn(IO(Some(testGetByIdExample)))
              response = basicRequest
                .get(uri"http://localhost:8080/api/v1/db/get/$newsId")
                .send(backendStub)
              _ <- response.asserting(_.code shouldBe Ok)
              _ <- response.asserting(_.body.isRight shouldBe true)
              _ <- response.asserting(_.body shouldBe Right(testGetByIdExample.asJson))
            } yield ()
          }

          "return none because Id doesn't exist" in {
            for {
              _ <- IO.unit
              _ = when(mockService.get(newsId)).thenReturn(IO(None))
              response = basicRequest
                .get(uri"http://localhost:8080/api/v1/db/get/$newsId")
                .send(backendStub)
              _ <- response.asserting(_.code shouldBe NotFound)
              _ <- response.asserting(_.body.isLeft shouldBe true)
              _ <- response.asserting(_.body shouldBe Left(resourceNotFoundGet.asJson))
            } yield ()
          }
        }).get
      }

      "deleteById" - {
        (for {
          _ <- Option(())
          mockService = mock[NewsService[IO]]
          mockUserService = mock[UserService[IO]]
          backendStub = TapirStubInterpreter(SttpBackendStub(new CatsMonadError[IO]()))
            .whenServerEndpointRunLogic(
              NewsController.make[IO](mockService, mockUserService).deleteNews,
            )
            .backend()
        } yield {
          "delete news with existing Id" in {
            for {
              _ <- IO.unit
              _ = when(mockService.delete(newsId2)).thenReturn(IO(Some(testDeleteByIdExample)))
              response = basicRequest
                .delete(uri"http://localhost:8080/api/v1/db/delete/$newsId2")
                .send(backendStub)
              _ <- response.asserting(_.code shouldBe Ok)
              _ <- response.asserting(_.body.isRight shouldBe true)
              _ <- response.asserting(_.body shouldBe Right(testDeleteByIdExample.asJson))
            } yield ()
          }

          "return error because Id doesn't exist" in {
            for {
              _ <- IO.unit
              _ = when(mockService.delete(newsId2)).thenReturn(IO(None))
              response = basicRequest
                .delete(uri"http://localhost:8080/api/v1/db/delete/$newsId2")
                .send(backendStub)
              _ <- response.asserting(_.code shouldBe NotFound)
              _ <- response.asserting(_.body.isLeft shouldBe true)
              _ <- response.asserting(_.body shouldBe Left(resourceNotFoundDel.asJson))
            } yield ()
          }
        }).get
      }

      "all" - {
        (for {
          _ <- Option(())
          mockService = mock[NewsService[IO]]
          mockUserService = mock[UserService[IO]]
          backendStub = TapirStubInterpreter(SttpBackendStub(new CatsMonadError[IO]()))
            .whenServerEndpointRunLogic(
              NewsController.make[IO](mockService, mockUserService).allNews,
            )
            .backend()
        } yield {
          "return all existing news" in {
            for {
              _ <- IO.unit
              _ = when(mockService.list).thenReturn(IO(testAllExample))
              response = basicRequest
                .get(uri"http://localhost:8080/api/v1/db/all")
                .send(backendStub)
              _ <- response.asserting(_.code shouldBe Ok)
              _ <- response.asserting(_.body.isRight shouldBe true)
              _ <- response.asserting(_.body shouldBe Right(testAllExample.asJson))
            } yield ()
          }

          "return error, because there isn't any existing news" in {
            for {
              _ <- IO.unit
              _ = when(mockService.list).thenReturn(IO(List.empty))
              response = basicRequest
                .get(uri"http://localhost:8080/api/v1/db/all")
                .send(backendStub)
              _ <- response.asserting(_.code shouldBe NotFound)
              _ <- response.asserting(_.body.isLeft shouldBe true)
              _ <- response.asserting(_.body shouldBe Left(resourceNotFoundError.asJson))
            } yield ()
          }
        }).get
      }

      "getByKeyWord" - {
        (for {
          _ <- Option(())
          mockService = mock[NewsService[IO]]
          mockUserService = mock[UserService[IO]]
          backendStub = TapirStubInterpreter(SttpBackendStub(new CatsMonadError[IO]()))
            .whenServerEndpointRunLogic(
              NewsController.make[IO](mockService, mockUserService).getByKeyWordFromDB,
            )
            .backend()
        } yield {
          "return news with key word from db" in {
            for {
              _ <- IO.unit
              keyWord = "Insider"
              _ = when(mockService.getByKeyWordFromDB(keyWord))
                .thenReturn(IO(List(testGetByKeyWordExample)))
              response = basicRequest
                .get(uri"http://localhost:8080/api/v1/db/keyWord/$keyWord")
                .send(backendStub)
              _ <- response.asserting(_.code shouldBe Ok)
              _ <- response.asserting(_.body.isRight shouldBe true)
              _ <- response.asserting(_.body shouldBe Right(List(testGetByKeyWordExample).asJson))
            } yield ()
          }

          "return error, because there isn't any existing news" in {
            for {
              _ <- IO.unit
              keyWord = "Bitcoin"
              _ = when(mockService.getByKeyWordFromDB(keyWord)).thenReturn(IO(List.empty))
              response = basicRequest
                .get(uri"http://localhost:8080/api/v1/db/keyWord/$keyWord")
                .send(backendStub)
              _ <- response.asserting(_.body.isLeft shouldBe true)
              _ <- response.asserting(_.body.isLeft shouldBe true)
              _ <- response.asserting(_.body shouldBe Left(resourceNotFoundByKeyWord.asJson))
            } yield ()
          }
        }).get
      }

      "getByPublishedRange" - {
        (for {
          _ <- Option(())
          mockService = mock[NewsService[IO]]
          mockUserService = mock[UserService[IO]]
          backendStub = TapirStubInterpreter(SttpBackendStub(new CatsMonadError[IO]()))
            .whenServerEndpointRunLogic(
              NewsController.make[IO](mockService, mockUserService).getNewsByPublishedRange,
            )
            .backend()
          start = LocalDate.parse("2023-11-10")
          end = LocalDate.parse("2023-12-12")
          zStart = start.atStartOfDay(ZoneId.systemDefault())
          zEnd = end.atStartOfDay(ZoneId.systemDefault())
        } yield {
          "return news by date range from db" in {
            for {
              _ <- IO.unit
              _ = when(mockService.listByDate(zStart, zEnd))
                .thenReturn(IO(List(testGetByKeyWordExample)))
              response = basicRequest
                .get(uri"http://localhost:8080/api/v1/db/dateRange/$start/$end")
                .send(backendStub)
              _ <- response.asserting(_.code shouldBe Ok)
              _ <- response.asserting(_.body.isRight shouldBe true)
              _ <- response.asserting(_.body shouldBe Right(List(testGetByKeyWordExample).asJson))
            } yield ()
          }

          "return error, because there isn't any news in data range" in {
            for {
              _ <- IO.unit
              _ = when(mockService.listByDate(zStart, zEnd)).thenReturn(IO(List.empty))
              response = basicRequest
                .get(uri"http://localhost:8080/api/v1/db/dateRange/$start/$end")
                .send(backendStub)
              _ <- response.asserting(_.code shouldBe NotFound)
              _ <- response.asserting(_.body.isLeft shouldBe true)
              _ <- response.asserting(
                _.body shouldBe Left(
                  Right(
                    ResourceNotFound("Сохранённые новости в данном диапазоне не найдены"),
                  ).asJson,
                ),
              )
            } yield ()
          }

          "return error, because start date after end date" in {
            for {
              _ <- IO.unit
              start = LocalDate.parse("2023-12-15")
              end = LocalDate.parse("2023-12-12")
              response = basicRequest
                .get(uri"http://localhost:8080/api/v1/db/dateRange/$start/$end")
                .send(backendStub)
              _ <- response.asserting(_.code shouldBe StatusCode(400))
              _ <- response.asserting(_.body.isLeft shouldBe true)
              _ <- response.asserting(
                _.body shouldBe Left(
                  Right(
                    UserBadRequest("Начальная дата не может быть после конечной даты"),
                  ).asJson,
                ),
              )
            } yield ()
          }
        }).get
      }
    }).get
  }

  "news-api" - {
    "getNewsByKeyWord" - {
      (for {
        _ <- Option(())
        username = "Admin"
        password = "test"
        mockService = mock[NewsService[IO]]
        mockUserService = mock[UserService[IO]]
        _ = when(mockUserService.isExist(UsernamePassword(username, Some(password))))
          .thenReturn(IO(true))
        backendStub = TapirStubInterpreter(SttpBackendStub(new CatsMonadError[IO]()))
          .whenServerEndpointRunLogic(
            NewsController.make[IO](mockService, mockUserService).getNewsByKeyWord,
          )
          .backend()
        credentials = s"$username:$password"
        base64Credentials =
          java.util.Base64.getEncoder.encodeToString(credentials.getBytes("UTF-8"))
        authorizationHeader = s"Basic $base64Credentials"
        keyWord = "Insider"
      } yield {
        "return news with key word" in {
          for {
            _ <- IO.unit
            _ = when(mockService.getByKeyWord(keyWord))
              .thenReturn(IO(Some(okAPIExample)))
            response = basicRequest
              .headers(Map("Authorization" -> authorizationHeader))
              .get(uri"http://localhost:8080/api/v1/news-api/keyWord/$keyWord")
              .send(backendStub)
            _ <- response.asserting(_.code shouldBe Ok)
            _ <- response.asserting(_.body.isRight shouldBe true)
            _ <- response.asserting(_.body shouldBe Right(okAPIExample.asJson))
          } yield ()
        }

        "return response with no results" in {
          for {
            _ <- IO.unit
            _ = when(mockService.getByKeyWord(keyWord))
              .thenReturn(IO(Some(notFoundAPIExample)))
            response = basicRequest
              .headers(Map("Authorization" -> authorizationHeader))
              .get(uri"http://localhost:8080/api/v1/news-api/keyWord/$keyWord")
              .send(backendStub)
            _ <- response.asserting(_.code shouldEqual NotFound)
            _ <- response.asserting(_.body.isLeft shouldBe true)
            _ <- response.asserting(
              _.body shouldBe Left(
                Right(
                  ResourceNotFound(s"Новости по ключевому слову $keyWord не были найдены"),
                ).asJson,
              ),
            )
          } yield ()
        }

        "return error because of internal server error" in {
          for {
            _ <- IO.unit
            _ = when(mockService.getByKeyWord(keyWord))
              .thenReturn(IO(None))
            response = basicRequest
              .headers(Map("Authorization" -> authorizationHeader))
              .get(uri"http://localhost:8080/api/v1/news-api/keyWord/$keyWord")
              .send(backendStub)
            _ <- response.asserting(_.code shouldBe InternalServerError)
            _ <- response.asserting(_.body.isLeft shouldBe true)
            _ <- response.asserting(
              _.body shouldBe Left(
                Left(
                  ServerError(
                    s"Проблема отправки запроса на внешний сервис:" +
                      s" убедитесь, что запрос отправляемый на News.org правильный",
                  ),
                ).asJson,
              ),
            )
          } yield ()
        }

        "fail authentication" in {
          for {
            _ <- IO.unit
            _ = when(mockUserService.isExist(UsernamePassword(username, Some(password))))
              .thenReturn(IO(false))
            response = basicRequest
              .headers(Map("Authorization" -> authorizationHeader))
              .get(uri"http://localhost:8080/api/v1/news-api/keyWord/$keyWord")
              .send(backendStub)
            _ <- response.asserting(_.code shouldBe Unauthorized)
            _ <- response.asserting(_.body.isLeft shouldBe true)
            _ <- response.asserting(
              _.body shouldBe Left(
                Right(
                  AuthorizationFail(s"Проблема авторизации"),
                ).asJson,
              ),
            )
          } yield ()
        }
      }).get
    }

    "getHeadlinesByCategory" - {
      (for {
        _ <- Option(())
        mockService = mock[NewsService[IO]]
        mockUserService = mock[UserService[IO]]
        backendStub = TapirStubInterpreter(SttpBackendStub(new CatsMonadError[IO]()))
          .whenServerEndpointRunLogic(
            NewsController.make[IO](mockService, mockUserService).getHeadlinesByCategory,
          )
          .backend()
      } yield {
        "return news by category" in {
          for {
            _ <- IO.unit
            _ = when(mockService.getHeadlinesByCategory(Business))
              .thenReturn(IO(Some(okAPIExample)))
            response = basicRequest
              .get(uri"http://localhost:8080/api/v1/news-api/category/$Business")
              .send(backendStub)
            _ <- response.asserting(_.code shouldBe Ok)
            _ <- response.asserting(_.body.isRight shouldBe true)
            _ <- response.asserting(_.body shouldBe Right(okAPIExample.asJson))
          } yield ()
        }

        "handel internal server error" in {
          for {
            _ <- IO.unit
            _ = when(mockService.getHeadlinesByCategory(Technology))
              .thenReturn(IO(None))
            response = basicRequest
              .get(uri"http://localhost:8080/api/v1/news-api/category/$Technology")
              .send(backendStub)
            _ <- response.asserting(_.code shouldEqual InternalServerError)
            _ <- response.asserting(_.body.isLeft shouldBe true)
            _ <- response.asserting(
              _.body shouldBe Left(
                Left(
                  ServerError(
                    s"Проблема отправки запроса на внешний сервис:" +
                      s" убедитесь, что запрос отправляемый на News.org правильный",
                  ),
                ).asJson,
              ),
            )
          } yield ()
        }

        "handel internal api error" in {
          for {
            _ <- IO.unit
            _ = when(mockService.getHeadlinesByCategory(Technology))
              .thenReturn(IO(Some(errorAPIExample)))
            response = basicRequest
              .get(uri"http://localhost:8080/api/v1/news-api/category/$Technology")
              .send(backendStub)
            _ <- response.asserting(_.code shouldEqual InternalServerError)
            _ <- response.asserting(_.body.isLeft shouldBe true)
            _ <- response.asserting(
              _.body shouldBe Left(
                Left(ServerError(s"Ошибка на стороне внешнего сервиса")).asJson,
              ),
            )
          } yield ()
        }
      }).get
    }

    "getHeadlinesByCountry" - {
      (for {
        _ <- Option(())
        mockService = mock[NewsService[IO]]
        mockUserService = mock[UserService[IO]]
        backendStub = TapirStubInterpreter(SttpBackendStub(new CatsMonadError[IO]()))
          .whenServerEndpointRunLogic(
            NewsController.make[IO](mockService, mockUserService).getHeadlinesByCountry,
          )
          .backend()
      } yield {
        "return news by country" in {
          for {
            _ <- IO.unit
            _ = when(mockService.getHeadlinesByCountry(ru))
              .thenReturn(IO(Some(okAPIExample)))
            response = basicRequest
              .get(uri"http://localhost:8080/api/v1/news-api/country/$ru")
              .send(backendStub)
            _ <- response.asserting(_.code shouldBe Ok)
            _ <- response.asserting(_.body.isRight shouldBe true)
            _ <- response.asserting(_.body shouldBe Right(okAPIExample.asJson))
          } yield ()
        }

        "handel internal server error" in {
          for {
            _ <- IO.unit
            _ = when(mockService.getHeadlinesByCountry(ru))
              .thenReturn(IO(None))
            response = basicRequest
              .get(uri"http://localhost:8080/api/v1/news-api/country/$ru")
              .send(backendStub)
            _ <- response.asserting(_.code shouldEqual InternalServerError)
            _ <- response.asserting(_.body.isLeft shouldBe true)
            _ <- response.asserting(
              _.body shouldBe Left(
                Left(
                  ServerError(
                    s"Проблема отправки запроса на внешний сервис:" +
                      s" убедитесь, что запрос отправляемый на News.org правильный",
                  ),
                ).asJson,
              ),
            )
          } yield ()
        }

        "handel internal api error" in {
          for {
            _ <- IO.unit
            _ = when(mockService.getHeadlinesByCountry(ru))
              .thenReturn(IO(Some(errorAPIExample)))
            response = basicRequest
              .get(uri"http://localhost:8080/api/v1/news-api/country/$ru")
              .send(backendStub)
            _ <- response.asserting(_.code shouldEqual InternalServerError)
            _ <- response.asserting(_.body.isLeft shouldBe true)
            _ <- response.asserting(
              _.body shouldBe Left(
                Left(ServerError(s"Ошибка на стороне внешнего сервиса")).asJson,
              ),
            )
          } yield ()
        }
      }).get
    }
  }
}
