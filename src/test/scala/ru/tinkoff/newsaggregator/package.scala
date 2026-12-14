package ru.tinkoff

import cats.Id
import cats.effect.std.UUIDGen
import sttp.monad.{MonadError => SttpMonadError}

import java.util.UUID

package object newsaggregator {
  implicit object UuidGen extends UUIDGen[Id] {
    override def randomUUID: Id[UUID] = UUID.randomUUID()
  }

  final class FixedUuidGen(id: UUID) extends UUIDGen[Id] {
    override def randomUUID: Id[UUID] = id
  }

  object MonadError extends SttpMonadError[Id] {
    override def unit[T](t: T): Id[T] = t
    override def map[T, T2](fa: Id[T])(f: T => T2): Id[T2] = f(fa)
    override def flatMap[T, T2](fa: Id[T])(f: T => Id[T2]): Id[T2] = f(fa)
    override def error[T](t: Throwable): Id[T] = throw t
    override def handleWrappedError[T](rt: Id[T])(h: PartialFunction[Throwable, Id[T]]): Id[T] =
      rt
    override def ensure[T](f: Id[T], e: => Id[Unit]): Id[T] =
      try f
      finally e
    override def handleError[T](f: => Id[T])(h: PartialFunction[Throwable, Id[T]]): Id[T] =
      try f
      catch { case e if h.isDefinedAt(e) => h(e) }
    override def eval[T](t: => T): Id[T] = t
    override def flatten[T](f: Id[Id[T]]): Id[T] = f
  }
}
