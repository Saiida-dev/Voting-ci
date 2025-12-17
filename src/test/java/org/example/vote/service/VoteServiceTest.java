package org.example.vote.service;

import org.example.vote.model.Vote;
import org.example.vote.repo.InMemoryVoteRepository;
import org.example.vote.repo.VoteRepository;
import org.example.vote.strategy.PluralityCountingStrategy;
import org.example.vote.strategy.RankedChoiceStrategy;
import org.example.vote.factory.RepositoryFactory;
import org.example.vote.observer.VoteListener;
import org.junit.jupiter.api.*;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Collections;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class VoteServiceTest {

    private VoteService service;
    private VoteRepository repo;

    @BeforeEach
    void setUp() {
        repo = new InMemoryVoteRepository();
        service = new VoteService(repo);
    }
    
    // --- Basic Service & Repo Tests (5 tests) ---

    @Test
    void testCastVoteStoresInRepo() {
        service.cast(new Vote("v1", "Alice", System.currentTimeMillis()));
        assertEquals(1, repo.findAll().size());
        assertEquals("Alice", repo.findAll().get(0).candidateId());
    }

    @Test
    void testCastMultipleVotes() {
        service.cast(new Vote("v1", "Alice", System.currentTimeMillis()));
        service.cast(new Vote("v2", "Bob", System.currentTimeMillis()));
        assertEquals(2, repo.findAll().size());
    }
    
    @Test
    void testRepoClear() {
        service.cast(new Vote("v1", "Alice", 100L));
        service.reset();
        assertTrue(repo.findAll().isEmpty());
    }

    @Test
    void testVoteEquality() {
        Vote v1 = new Vote("u1", "c1", 100L);
        Vote v2 = new Vote("u1", "c1", 100L);
        assertEquals(v1, v2); // Record equality
    }

    @Test
    void testVoteToString() {
        Vote v = new Vote("user", "cand", 123L);
        assertTrue(v.toString().contains("user"));
    }

    // --- Strategy Tests (5 tests) ---

    @Test
    void testPluralityStrategyWinner() {
        service.cast(new Vote("v1", "Alice", 1L));
        service.cast(new Vote("v2", "Alice", 2L));
        service.cast(new Vote("v3", "Bob", 3L));
        
        Map<String, Integer> res = service.count(new PluralityCountingStrategy());
        assertEquals(2, res.get("Alice"));
        assertEquals(1, res.get("Bob"));
    }
    
    @Test
    void testPluralityStrategyEmpty() {
        Map<String, Integer> res = service.count(new PluralityCountingStrategy());
        assertTrue(res.isEmpty());
    }
    
    @Test
    void testPluralitySingleVote() {
        service.cast(new Vote("v1", "Alice", 1L));
        Map<String, Integer> res = service.count(new PluralityCountingStrategy());
        assertEquals(1, res.get("Alice"));
    }

    @Test
    void testRankedChoiceStrategyDelegation() {
        service.cast(new Vote("v1", "Alice", 1L));
        service.cast(new Vote("v2", "Bob", 2L));
        Map<String, Integer> res = service.count(new RankedChoiceStrategy());
        // Verify our mock implementation works as expected (weighted/simple count for now)
        assertEquals(1, res.get("Alice"));
        assertEquals(1, res.get("Bob"));
    }
    
    @Test
    void testRankedChoiceStrategyWithMultipleVotes() {
        service.cast(new Vote("v1", "Alice", 1L));
        service.cast(new Vote("v2", "Alice", 2L));
        Map<String, Integer> res = service.count(new RankedChoiceStrategy());
        assertEquals(2, res.get("Alice"));
    }

    // --- Factory Tests (3 tests) ---

    @Test
    void testFactoryCreatesInMemory() {
        VoteRepository r = RepositoryFactory.createRepo("memory");
        assertTrue(r instanceof InMemoryVoteRepository);
    }
    
    @Test
    void testFactoryCreatesFileRepo() {
        VoteRepository r = RepositoryFactory.createRepo("file");
        // We check class name since FileVoteRepository is a concrete class
        assertEquals("FileVoteRepository", r.getClass().getSimpleName());
    }
    
    @Test
    void testFactoryThrowsOnUnknown() {
        assertThrows(IllegalArgumentException.class, () -> RepositoryFactory.createRepo("unknown"));
    }

    // --- Observer Tests (3 tests) ---

    @Test
    void testListenerNotification() {
        AtomicInteger counter = new AtomicInteger(0);
        service.addListener(v -> counter.incrementAndGet());
        
        service.cast(new Vote("v1", "c1", 1L));
        assertEquals(1, counter.get());
    }
    
    @Test
    void testMultipleListeners() {
        AtomicInteger c1 = new AtomicInteger(0);
        AtomicInteger c2 = new AtomicInteger(0);
        
        service.addListener(v -> c1.incrementAndGet());
        service.addListener(v -> c2.incrementAndGet());
        
        service.cast(new Vote("v1", "c1", 1L));
        assertEquals(1, c1.get());
        assertEquals(1, c2.get());
    }
    
    @Test
    void testNoListeners() {
        // Should not throw exception
        assertDoesNotThrow(() -> service.cast(new Vote("v1","c1",1L)));
    }

    // --- Concurrency / Robustness Tests (4 tests) ---

    @Test
    void testConcurrentVoting() throws InterruptedException {
        int threads = 10;
        int votesPerThread = 100;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch latch = new CountDownLatch(threads);
        
        for(int i=0; i<threads; i++) {
            pool.submit(() -> {
                for(int j=0; j<votesPerThread; j++) {
                    service.cast(new Vote("u","c", System.currentTimeMillis()));
                }
                latch.countDown();
            });
        }
        latch.await();
        assertEquals(threads * votesPerThread, repo.findAll().size());
        pool.shutdown();
    }
    
    @Test
    void testEmptyRepoCount() {
        Map<String, Integer> res = service.count(new PluralityCountingStrategy());
        assertEquals(0, res.size());
    }
    
    @Test
    void testNullVoteSafe() {
        // Depending on impl, this might throw NPE or be ignored. 
        // Let's assume we want it to fail or be handled. 
        // Our current impl doesn't check null, so it would throw NPE. 
        // Let's verify it throws NPE (behavioral contract).
        assertThrows(NullPointerException.class, () -> service.cast(null));
    }
    
    // --- File Repo Specific Test (1 test) ---
    @Test
    void testFileRepoPersists() throws IOException {
        String testFile = "test_votes.db";
        VoteRepository fileRepo = RepositoryFactory.createRepo("file");
        // Use reflection or a test-specific way to set file path if possible, 
        // but for now we rely on the default behavior or standard File IO if we could inject path.
        // Since we can't easily inject path in our simple impl without changing code,
        // we will test the class directly with a constructor if we modify it or just trust the Factory for now.
        // Let's instantiate directly for testing with a custom file.
        
        org.example.vote.repo.FileVoteRepository fr = new org.example.vote.repo.FileVoteRepository(testFile);
        fr.clear(); // Ensure clean start
        fr.save(new Vote("fv1", "FileCand", 999L));
        
        // Read back
        var list = fr.findAll();
        assertEquals(1, list.size());
        assertEquals("FileCand", list.get(0).candidateId());
        
        // Cleanup
        fr.clear();
        Files.deleteIfExists(Paths.get(testFile));
    }
}
