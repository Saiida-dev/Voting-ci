# Voting CI Demo

Refactored Voting Application with modular architecture and CI/CD pipeline.

## Architecture

Refactored from `SpaghettiVotingApp.java` to:

- **Domain**: `Vote`, `Candidate` (Records)
- **Repository**: `VoteRepository`, `InMemoryVoteRepository` (Factory Pattern)
- **Strategy**: `CountingStrategy`, `PluralityCountingStrategy` (Strategy Pattern)
- **Observer**: `VoteListener`, `LoggingVoteListener` (Observer Pattern)
- **Service**: `VoteService` (Orchestrator)
- **App**: CLI Entrypoint

### UML Diagram

```mermaid
classDiagram
    class VoteService { +cast(Vote) +count(Strategy) }
    class VoteRepository { <<interface>> +save(Vote) +findAll() }
    class CountingStrategy { <<interface>> +count(List) }
    
    VoteRepository <|-- InMemoryVoteRepository
    VoteRepository <|-- FileVoteRepository
    CountingStrategy <|-- PluralityCountingStrategy
    CountingStrategy <|-- RankedChoiceStrategy
    
    VoteService --> VoteRepository
    VoteService ..> CountingStrategy
```

## How to Build

```bash
mvn clean install
```

## How to Run

```bash
mvn exec:java -Dexec.mainClass="org.example.vote.App"
```

## CI/CD

Pipeline includes:
1.  **Build**: Compiles code.
2.  **Test**: Runs JUnit tests.
3.  **Coverage**: Generates JaCoCo report.
4.  **SonarQube**: Analysis and Quality Gate.
