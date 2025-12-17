package org.example.vote.repo;

import org.example.vote.model.Vote;
import java.io.*;
import java.nio.file.*;
import java.util.*;

public class FileVoteRepository implements VoteRepository {
    private final Path filePath;
    
    public FileVoteRepository() {
        this.filePath = Paths.get("votes.db");
    }
    
    public FileVoteRepository(String filename) {
        this.filePath = Paths.get(filename);
    }
    
    @Override
    public synchronized void save(Vote vote) {
        try (PrintWriter out = new PrintWriter(new FileWriter(filePath.toFile(), true))) {
            // CSV format: voterId,candidateId,timestamp
            out.println(vote.voterId() + "," + vote.candidateId() + "," + vote.timestamp());
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
    
    @Override
    public synchronized List<Vote> findAll() {
        List<Vote> list = new ArrayList<>();
        if (!Files.exists(filePath)) return list;
        
        try (BufferedReader br = Files.newBufferedReader(filePath)) {
            String line;
            while ((line = br.readLine()) != null) {
                String[] parts = line.split(",");
                if (parts.length == 3) {
                    list.add(new Vote(parts[0], parts[1], Long.parseLong(parts[2])));
                }
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
        return list;
    }
    
    @Override
    public void clear() {
        try {
            Files.deleteIfExists(filePath);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
