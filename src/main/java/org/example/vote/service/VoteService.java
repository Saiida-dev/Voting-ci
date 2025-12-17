package org.example.vote.service;

import org.example.vote.model.Vote;
import org.example.vote.repo.VoteRepository;
import org.example.vote.strategy.CountingStrategy;
import org.example.vote.observer.VoteListener;
import java.util.*;

/**
 * Service layer orchestrating the voting process.
 * Manages repository interactions and notifies listeners.
 */
public class VoteService {
    private final VoteRepository repo;
    private final List<VoteListener> listeners = new ArrayList<>();
    
    /**
     * @param repo The repository strategies to use for persistence.
     */
    public VoteService(VoteRepository repo) {
        this.repo = repo;
    }
    
    /**
     * Registers a new listener for vote events.
     * @param l The listener to add.
     */
    public void addListener(VoteListener l) {
        listeners.add(l);
    }
    
    /**
     * Casts a vote, persists it, and notifies observers.
     * @param v The vote to cast.
     */
    public void cast(Vote v) {
        if(v == null) throw new NullPointerException("Vote cannot be null");
        repo.save(v);
        for(var l: listeners) {
            l.onVote(v);
        }
    }
    
    /**
     * Counts votes using the specified strategy.
     * @param strategy The counting algorithm to apply.
     * @return A map of candidate IDs to their vote counts.
     */
    public Map<String,Integer> count(CountingStrategy strategy) {
        return strategy.count(repo.findAll());
    }
    
    /**
     * Clears all votes from the repository.
     */
    public void reset() {
        repo.clear();
    }
}
