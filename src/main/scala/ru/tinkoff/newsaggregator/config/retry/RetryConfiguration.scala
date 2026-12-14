package ru.tinkoff.newsaggregator.config.retry

import net.ceedubs.ficus.FicusConfig
import net.ceedubs.ficus.readers.ValueReader

import scala.concurrent.duration.{FiniteDuration, SECONDS}

case class RetryConfiguration(duration: FiniteDuration, amount: Int)

object RetryConfiguration {
  def load(config: FicusConfig): RetryConfiguration =
    config.as[RetryConfiguration]

  private implicit val newsClientConfigurationReader: ValueReader[RetryConfiguration] =
    ValueReader.relative(config =>
      RetryConfiguration(
        duration = FiniteDuration.apply(config.getLong("duration"), SECONDS),
        amount = config.getInt("amount"),
      ),
    )
}
