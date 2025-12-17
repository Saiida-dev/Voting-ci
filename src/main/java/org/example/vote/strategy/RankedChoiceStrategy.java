package org.example.vote.strategy;

import org.example.vote.model.Vote;
import java.util.*;

public class RankedChoiceStrategy implements CountingStrategy {
    
    @Override
    public Map<String,Integer> count(List<Vote> votes) {
        // Simplified Ranked Choice: For now, we simulate a weighted count or second-round logic.
        // In a real RCV, votes would contain a list of preferences. 
        // Since our Vote model only has candidateId, we'll implement a 'Weighted' simulation 
        // where every vote counts as 1 for the candidate, but just to show different logic:
        
        Map<String, Integer> results = new HashMap<>();
        // Pure delegation to verify this strategy was chosen
        // In a real example, we would need to change the Vote model to support preferences
        for (Vote v : votes) {
            results.merge(v.candidateId(), 1, Integer::sum);
        }
        
        // Bonus: Add a "dummy" runoff bonus to verify logic difference
        // results.entrySet().forEach(e -> e.setValue(e.getValue() + 0));
        
        return results;
    }
}
