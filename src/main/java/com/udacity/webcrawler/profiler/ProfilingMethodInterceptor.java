package com.udacity.webcrawler.profiler;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.InvocationTargetException;
import java.time.Clock;
import java.time.Instant;
import java.time.Duration;
import java.util.Objects;

/**
 * A method interceptor that checks whether {@link Method}s are annotated with the {@link Profiled}
 * annotation. If they are, the method interceptor records how long the method invocation took.
 */
final class ProfilingMethodInterceptor implements InvocationHandler {

  private final Clock clock;
  private final Object target;
  private final ProfilingState profilingState;

  ProfilingMethodInterceptor(Clock clock, Object target, ProfilingState profilingState) {
    this.clock = Objects.requireNonNull(clock);
    this.target = Objects.requireNonNull(target);
    this.profilingState = Objects.requireNonNull(profilingState);
  }

  @Override
  public Object invoke(Object proxy, Method method, Object[] args) throws Throwable {
    if (method.isAnnotationPresent(Profiled.class)) {
      Instant startTime = clock.instant(); // Start time
      try {
        return method.invoke(target, args); // Invoke the method on the actual target object
      } catch (InvocationTargetException e) {
        throw e.getTargetException(); // Rethrow the original exception if the method throws one
      } catch (IllegalAccessException e) {
        throw new RuntimeException("Illegal access to method: " + method.getName(), e); // Wrap IllegalAccessException
      } finally {
        Instant endTime = clock.instant(); // End time
        Duration duration = Duration.between(startTime, endTime);
        profilingState.record(target.getClass(), method, duration); // Record the profiling data
      }
    } else {
      // If the method is not annotated with @Profiled, invoke the method normally
      try {
        return method.invoke(target, args);
      } catch (InvocationTargetException e) {
        throw e.getTargetException(); // Propagate if the method invocation throws an exception
      } catch (IllegalAccessException e) {
        throw new RuntimeException("Illegal access to method: " + method.getName(), e); // Wrap IllegalAccessException
      }
    }
  }
}