package org.example.vote;

import org.example.vote.model.Vote;
import org.example.vote.repo.VoteRepository;
import org.example.vote.service.VoteService;
import org.example.vote.factory.RepositoryFactory;
import org.example.vote.observer.LoggingVoteListener;
import org.example.vote.strategy.PluralityCountingStrategy;

import java.util.Scanner;

public class App {
    public static void main(String[] args) {
        // Wiring
        VoteRepository repo = RepositoryFactory.createRepo("memory");
        VoteService service = new VoteService(repo);
        service.addListener(new LoggingVoteListener());
        
        Scanner sc = new Scanner(System.in);
        System.out.println("Welcome to Modular VotingApp! Type 'vote <voter> <candidate>', 'count', or 'exit'");
        
        while(true) {
            String line = sc.nextLine();
            String[] parts = line.split("\\s+");
            String cmd = parts[0];
            
            if("exit".equalsIgnoreCase(cmd)) {
                break;
            } else if("vote".equalsIgnoreCase(cmd) && parts.length == 3) {
                String voter = parts[1];
                String candidate = parts[2];
                service.cast(new Vote(voter, candidate, System.currentTimeMillis()));
                System.out.println("Vote cast.");
            } else if("count".equalsIgnoreCase(cmd)) {
                var results = service.count(new PluralityCountingStrategy());
                System.out.println("Results: " + results);
            } else {
                System.out.println("Unknown command or invalid args");
            }
        }
        sc.close();
    }
}
