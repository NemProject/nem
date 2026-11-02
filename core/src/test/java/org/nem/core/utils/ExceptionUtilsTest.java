package org.nem.core.utils;

import java.io.IOException;
import java.util.concurrent.ExecutionException;
import java.util.function.Supplier;
import org.hamcrest.MatcherAssert;
import org.hamcrest.core.*;
import org.junit.jupiter.api.*;

public class ExceptionUtilsTest {

	// region propagate

	@Test
	public void propagateReturnsResultOnSuccess() {
		// Act:
		final int result = ExceptionUtils.propagate(() -> 7);

		// Assert:
		MatcherAssert.assertThat(result, IsEqual.equalTo(7));
	}

	@Test
	public void propagateAllowsRuntimeExceptionsToPropagate() {
		Assertions.assertThrows(IllegalArgumentException.class, () -> {
			// Act:
			ExceptionUtils.propagate(() -> {
				throw new IllegalArgumentException();
			});
		});
	}

	@Test
	public void propagateWrapsCheckedExceptionsInRuntimeExceptionByDefault() {
		Assertions.assertThrows(RuntimeException.class, () -> {
			// Act:
			ExceptionUtils.propagate(() -> {
				throw new IOException();
			});
		});
	}

	@Test
	public void propagateCanWrapCheckedExceptionsInCustomRuntimeException() {
		Assertions.assertThrows(IllegalArgumentException.class, () -> {
			// Act:
			ExceptionUtils.propagate(() -> {
				throw new IOException();
			}, IllegalArgumentException::new);
		});
	}

	@Test
	public void propagateUnwrapsUncheckedExecutionExceptions() {
		Assertions.assertThrows(IllegalArgumentException.class, () -> {
			// Act:
			ExceptionUtils.propagate(() -> {
				throw new MockExecutionException(new IllegalArgumentException());
			});
		});
	}

	@Test
	public void propagateWrapsCheckedExecutionExceptionsInRuntimeExceptionByDefault() {
		Assertions.assertThrows(RuntimeException.class, () -> {
			// Act:
			ExceptionUtils.propagate(() -> {
				throw new MockExecutionException(new IOException());
			});
		});
	}

	@Test
	public void propagateCanWrapCheckedExecutionExceptionsInCustomRuntimeException() {
		Assertions.assertThrows(IllegalArgumentException.class, () -> {
			// Act:
			ExceptionUtils.propagate(() -> {
				throw new MockExecutionException(new IOException());
			}, IllegalArgumentException::new);
		});
	}

	@Test
	public void propagateMapsInterruptedExceptionToIllegalStateException() throws InterruptedException {
		// Arrange:
		final InterruptedExceptionTestRunner runner = new InterruptedExceptionTestRunner(() -> ExceptionUtils.propagate(() -> {
			Thread.sleep(1000);
			return null;
		}));

		// Act:
		runner.run();

		// Assert:
		MatcherAssert.assertThat(runner.getUnhandledException(), IsNull.notNullValue());
		MatcherAssert.assertThat(runner.getUnhandledException(), IsInstanceOf.instanceOf(IllegalStateException.class));
	}

	@Test
	public void propagateSetsThreadInterruptFlagWhenMappingInterruptedException() throws InterruptedException {
		// Arrange:
		final InterruptedExceptionTestRunner runner = new InterruptedExceptionTestRunner(() -> ExceptionUtils.propagate(() -> {
			Thread.sleep(1000);
			return null;
		}));

		// Act:
		runner.run();

		// Assert:
		MatcherAssert.assertThat(runner.isInterruptedPreRun(), IsEqual.equalTo(false));
		MatcherAssert.assertThat(runner.isInterruptedPostRun(), IsEqual.equalTo(true));
	}

	// endregion

	// region propagateVoid

	@Test
	public void propagateVoidDoesNotThrowExceptionOnSuccess() {
		// Act:
		ExceptionUtils.propagateVoid(() -> {
		});

		// Assert: (no exception)
	}

	@Test
	public void propagateVoidAllowsRuntimeExceptionsToPropagate() {
		Assertions.assertThrows(IllegalArgumentException.class, () -> {
			// Act:
			ExceptionUtils.propagateVoid(() -> {
				throw new IllegalArgumentException();
			});
		});
	}

	@Test
	public void propagateVoidWrapsCheckedExceptionsInRuntimeExceptionByDefault() {
		Assertions.assertThrows(RuntimeException.class, () -> {
			// Act:
			ExceptionUtils.propagateVoid(() -> {
				throw new IOException();
			});
		});
	}

	@Test
	public void propagateVoidCanWrapCheckedExceptionsInCustomRuntimeException() {
		Assertions.assertThrows(IllegalArgumentException.class, () -> {
			// Act:
			ExceptionUtils.propagateVoid(() -> {
				throw new IOException();
			}, IllegalArgumentException::new);
		});
	}

	@Test
	public void propagateVoidUnwrapsUncheckedExecutionExceptions() {
		Assertions.assertThrows(IllegalArgumentException.class, () -> {
			// Act:
			ExceptionUtils.propagateVoid(() -> {
				throw new MockExecutionException(new IllegalArgumentException());
			});
		});
	}

	@Test
	public void propagateVoidWrapsCheckedExecutionExceptionsInRuntimeExceptionByDefault() {
		Assertions.assertThrows(RuntimeException.class, () -> {
			// Act:
			ExceptionUtils.propagateVoid(() -> {
				throw new MockExecutionException(new IOException());
			});
		});
	}

	@Test
	public void propagateVoidCanWrapCheckedExecutionExceptionsInCustomRuntimeException() {
		Assertions.assertThrows(IllegalArgumentException.class, () -> {
			// Act:
			ExceptionUtils.propagateVoid(() -> {
				throw new MockExecutionException(new IOException());
			}, IllegalArgumentException::new);
		});
	}

	@Test
	public void propagateVoidMapsInterruptedExceptionToIllegalStateException() throws InterruptedException {
		// Arrange:
		final InterruptedExceptionTestRunner runner = new InterruptedExceptionTestRunner(() -> {
			ExceptionUtils.propagateVoid(() -> Thread.sleep(1000));
			return null;
		});

		// Act:
		runner.run();

		// Assert:
		MatcherAssert.assertThat(runner.getUnhandledException(), IsNull.notNullValue());
		MatcherAssert.assertThat(runner.getUnhandledException(), IsInstanceOf.instanceOf(IllegalStateException.class));
	}

	@Test
	public void propagateVoidSetsThreadInterruptFlagWhenMappingInterruptedException() throws InterruptedException {
		// Arrange:
		final InterruptedExceptionTestRunner runner = new InterruptedExceptionTestRunner(() -> {
			ExceptionUtils.propagateVoid(() -> Thread.sleep(1000));
			return null;
		});

		// Act:
		runner.run();

		// Assert:
		MatcherAssert.assertThat(runner.isInterruptedPreRun(), IsEqual.equalTo(false));
		MatcherAssert.assertThat(runner.isInterruptedPostRun(), IsEqual.equalTo(true));
	}

	// endregion

	private class InterruptedExceptionTestRunner {

		private final Thread blockingThread;

		private boolean isInterruptedPreRun;
		private boolean isInterruptedPostRun;
		private Throwable unhandledException;

		public InterruptedExceptionTestRunner(final Supplier<Void> supplier) {
			this.blockingThread = new Thread(() -> {
				this.isInterruptedPreRun = Thread.currentThread().isInterrupted();

				try {
					supplier.get();
				} finally {
					this.isInterruptedPostRun = Thread.currentThread().isInterrupted();
				}
			});

			this.blockingThread.setUncaughtExceptionHandler((t, e) -> this.unhandledException = e);
		}

		public boolean isInterruptedPreRun() {
			return this.isInterruptedPreRun;
		}

		public boolean isInterruptedPostRun() {
			return this.isInterruptedPostRun;
		}

		public Throwable getUnhandledException() {
			return this.unhandledException;
		}

		public void run() throws InterruptedException {
			this.blockingThread.start();
			Thread.sleep(10);

			this.blockingThread.interrupt();
			this.blockingThread.join();
		}
	}

	@SuppressWarnings("serial")
	private class MockExecutionException extends ExecutionException {

		public MockExecutionException(final Throwable cause) {
			super(cause);
		}
	}
}
