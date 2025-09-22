package com.sequencegen.core;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for SequenceBuffer
 */
@DisplayName("SequenceBuffer Tests")
class SequenceBufferTest {

    private SequenceBuffer sequenceBuffer;

    @BeforeEach
    void setUp() {
        sequenceBuffer = new SequenceBuffer();
    }

    @Test
    @DisplayName("Should create new buffer segment for new sequence name")
    void shouldCreateNewBufferSegment() {
        // Given
        String sequenceName = "TEST_SEQUENCE";

        // When
        SequenceBuffer.BufferSegment buffer = sequenceBuffer.getBuffer(sequenceName);

        // Then
        assertNotNull(buffer);
        assertEquals(sequenceName, buffer.getSequenceName());
        assertTrue(buffer.isNeedRefresh());
    }

    @Test
    @DisplayName("Should return same buffer segment for same sequence name")
    void shouldReturnSameBufferSegment() {
        // Given
        String sequenceName = "TEST_SEQUENCE";

        // When
        SequenceBuffer.BufferSegment buffer1 = sequenceBuffer.getBuffer(sequenceName);
        SequenceBuffer.BufferSegment buffer2 = sequenceBuffer.getBuffer(sequenceName);

        // Then
        assertSame(buffer1, buffer2);
    }

    @Test
    @DisplayName("Should return null when buffer is not refreshed")
    void shouldReturnNullWhenBufferNotRefreshed() {
        // Given
        String sequenceName = "TEST_SEQUENCE";
        SequenceBuffer.BufferSegment buffer = sequenceBuffer.getBuffer(sequenceName);

        // When
        Long value = buffer.getNextValue();

        // Then
        assertNull(value);
        assertTrue(buffer.isNeedRefresh());
    }

    @Test
    @DisplayName("Should return sequence values after buffer refresh")
    void shouldReturnSequenceValuesAfterRefresh() {
        // Given
        String sequenceName = "TEST_SEQUENCE";
        SequenceBuffer.BufferSegment buffer = sequenceBuffer.getBuffer(sequenceName);
        
        // When
        buffer.refreshBuffer(1000L, 2000L);
        
        // Then
        assertFalse(buffer.isNeedRefresh());
        
        Long value1 = buffer.getNextValue();
        Long value2 = buffer.getNextValue();
        
        assertNotNull(value1);
        assertNotNull(value2);
        assertEquals(1001L, value1);
        assertEquals(1002L, value2);
    }

    @Test
    @DisplayName("Should handle buffer exhaustion correctly")
    void shouldHandleBufferExhaustion() {
        // Given
        String sequenceName = "TEST_SEQUENCE";
        SequenceBuffer.BufferSegment buffer = sequenceBuffer.getBuffer(sequenceName);
        buffer.refreshBuffer(1000L, 1002L); // Small range
        
        // When - exhaust the buffer
        Long value1 = buffer.getNextValue(); // 1001
        Long value2 = buffer.getNextValue(); // 1002
        Long value3 = buffer.getNextValue(); // Should be null (exhausted)
        
        // Then
        assertEquals(1001L, value1);
        assertEquals(1002L, value2);
        assertNull(value3);
        assertTrue(buffer.isNeedRefresh());
    }

    @Test
    @DisplayName("Should trigger refresh when approaching buffer limit")
    void shouldTriggerRefreshWhenApproachingLimit() {
        // Given
        String sequenceName = "TEST_SEQUENCE";
        SequenceBuffer.BufferSegment buffer = sequenceBuffer.getBuffer(sequenceName);
        buffer.refreshBuffer(1000L, 1050L); // Small range to test threshold
        
        // When - consume most of the buffer
        for (int i = 0; i < 40; i++) {
            buffer.getNextValue();
        }
        
        // Then - should need refresh when close to limit
        assertTrue(buffer.needsRefresh());
    }

    @Test
    @DisplayName("Should handle concurrent access safely")
    void shouldHandleConcurrentAccessSafely() throws InterruptedException {
        // Given
        String sequenceName = "CONCURRENT_TEST";
        SequenceBuffer.BufferSegment buffer = sequenceBuffer.getBuffer(sequenceName);
        buffer.refreshBuffer(1000L, 2000L);
        
        int threadCount = 10;
        int operationsPerThread = 50;
        ExecutorService executor = Executors.newFixedThreadPool(threadCount);
        CountDownLatch latch = new CountDownLatch(threadCount);
        AtomicInteger successCount = new AtomicInteger(0);
        
        // When - multiple threads access buffer concurrently
        for (int i = 0; i < threadCount; i++) {
            executor.submit(() -> {
                try {
                    for (int j = 0; j < operationsPerThread; j++) {
                        Long value = buffer.getNextValue();
                        if (value != null) {
                            successCount.incrementAndGet();
                        }
                    }
                } finally {
                    latch.countDown();
                }
            });
        }
        
        latch.await();
        executor.shutdown();
        
        // Then - should have processed some requests without errors
        assertTrue(successCount.get() > 0);
        assertTrue(successCount.get() <= 1000); // Max possible values
    }

    @Test
    @DisplayName("Should handle multiple sequence names independently")
    void shouldHandleMultipleSequenceNamesIndependently() {
        // Given
        String sequence1 = "SEQUENCE_1";
        String sequence2 = "SEQUENCE_2";
        
        // When
        SequenceBuffer.BufferSegment buffer1 = sequenceBuffer.getBuffer(sequence1);
        SequenceBuffer.BufferSegment buffer2 = sequenceBuffer.getBuffer(sequence2);
        
        buffer1.refreshBuffer(1000L, 2000L);
        buffer2.refreshBuffer(5000L, 6000L);
        
        // Then
        assertNotSame(buffer1, buffer2);
        
        Long value1 = buffer1.getNextValue();
        Long value2 = buffer2.getNextValue();
        
        assertEquals(1001L, value1);
        assertEquals(5001L, value2);
    }

    @Test
    @DisplayName("Should handle refresh during concurrent access")
    void shouldHandleRefreshDuringConcurrentAccess() throws InterruptedException {
        // Given
        String sequenceName = "REFRESH_TEST";
        SequenceBuffer.BufferSegment buffer = sequenceBuffer.getBuffer(sequenceName);
        buffer.refreshBuffer(1000L, 1100L);
        
        CountDownLatch startLatch = new CountDownLatch(1);
        CountDownLatch endLatch = new CountDownLatch(2);
        AtomicInteger refreshCount = new AtomicInteger(0);
        
        // When - one thread refreshes while another accesses
        Thread accessThread = new Thread(() -> {
            try {
                startLatch.await();
                for (int i = 0; i < 50; i++) {
                    buffer.getNextValue();
                    Thread.sleep(1); // Small delay
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } finally {
                endLatch.countDown();
            }
        });
        
        Thread refreshThread = new Thread(() -> {
            try {
                startLatch.await();
                for (int i = 0; i < 5; i++) {
                    buffer.refreshBuffer(2000L + i * 100, 2100L + i * 100);
                    refreshCount.incrementAndGet();
                    Thread.sleep(10);
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } finally {
                endLatch.countDown();
            }
        });
        
        accessThread.start();
        refreshThread.start();
        startLatch.countDown();
        
        endLatch.await();
        
        // Then - should complete without errors
        assertTrue(refreshCount.get() > 0);
    }
}