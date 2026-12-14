package ru.tinkoff.newsaggregator.config.newsclient

import net.ceedubs.ficus.FicusConfig
import net.ceedubs.ficus.readers.ValueReader

import java.util.concurrent.TimeUnit
import scala.concurrent.duration.FiniteDuration

case class NewsClientConfiguration(url: String, timeout: FiniteDuration, key: String)

object NewsClientConfiguration {
  def load(config: FicusConfig): NewsClientConfiguration =
    config.as[NewsClientConfiguration]

  private implicit val newsClientConfigurationReader: ValueReader[NewsClientConfiguration] =
    ValueReader.relative(config =>
      NewsClientConfiguration(
        url = config.getString("url"),
        timeout = FiniteDuration.apply(config.getLong("timeout"), TimeUnit.MILLISECONDS),
        key = config.getString("key"),
      ),
    )
}
