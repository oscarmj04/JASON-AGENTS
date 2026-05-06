# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project Overview

This is a Jason 3.3.0 multi-agent system simulating home automation with medication management. The system features three intelligent agents (robot, owner, auxiliar) coordinating medication delivery, battery management, and home automation tasks in a simulated smart home environment.

## Build and Run Commands

### Development Commands
```bash
# Run the application (primary command)
./gradlew run

# Run with Jade infrastructure and GUI
./gradlew runJade

# Build the project
./gradlew build

# Create standalone JAR
./gradlew shadowJar

# Run standalone JAR
java -jar build/libs/jason-assistantHome-all.jar
```

### Gradle Configuration
- Uses Jason 3.3.0 framework
- Shadow plugin for creating fat JARs
- Default task is `run`
- Main class: `jason.infra.local.RunLocalMAS`

## Architecture

### Multi-Agent System Structure
The system is defined in `assistantHome.mas2j` with three agents:

1. **Robot Agent** (`robot.asl`): Main medication delivery robot with inventory management
2. **Owner Agent** (`owner.asl`): Human resident simulation with daily activities  
3. **Auxiliar Agent** (`auxiliar.asl`): Assistant robot for medication retrieval and backup

### Environment Simulation (`domotic` package)
- **HouseEnv.java**: Jason environment interface, action processing, perception management
- **HouseModel.java**: Grid-based world state (12x24 cells), medication inventory (HashMap), battery systems
- **HouseView.java**: GUI visualization with real-time agent positions and status
- **Calendar.java**: Time simulation with 24-hour cycles and event scheduling
- **AStar.java**: A* pathfinding for agent navigation

### Key Systems
- **Medication Management**: 5 medication types with expiration tracking, automatic schedule updates
- **Battery Management**: Multi-level battery systems with emergency protocols and charging coordination
- **Agent Coordination**: Complex interaction patterns between agents for task completion

## Development Guidelines

### Agent Logic Files (.asl)
- Located in `src/agt/`
- Follow Jason AgentSpeak syntax
- Key patterns: belief management, plan rules, inter-agent communication

### Java Environment Code
- Located in `src/main/env/domotic/`
- Extend Jason's Environment class for HouseEnv
- Use percepts and actions for agent-environment interaction
- Maintain consistent grid coordinates (0-11 x, 0-23 y)

### Utility Classes
- **chat.java**: OpenAI integration for conversational AI
- **check.java**: Time management utilities

### File Structure
```
src/
├── agt/                    # Agent logic files (.asl)
├── main/
│   ├── env/domotic/       # Environment simulation
│   ├── java/              # Utility classes  
│   └── resources/doc/     # Documentation and assets
```

## Testing and Debugging

### GUI Mode
Enable GUI for visual debugging: environment starts with `gui` parameter by default in `assistantHome.mas2j`

### Debugging Options
```bash
# Run with debug mode
./gradlew run --args="assistantHome.mas2j --debug --no-net"

# Custom logging configuration  
./gradlew run --args="assistantHome.mas2j --log-conf l.p"
```

### Common Development Tasks
- Monitor agent beliefs and goals through Jason IDE
- Use print actions in .asl files for debugging
- Check HouseView GUI for visual state verification
- Modify Calendar time speed for faster testing

## Key Implementation Details

### Agent Communication
- Use `tell` and `ask` performatives for inter-agent communication
- Coordinate medication delivery through belief sharing
- Emergency protocols for battery assistance

### State Management
- HouseModel maintains centralized world state
- Agents update beliefs based on environment percepts
- Battery levels and medication inventory tracked in real-time

### Pathfinding Integration
- AStar.java provides obstacle-aware navigation
- Integrate with agent movement actions in HouseEnv
- Handle dynamic obstacles (other agents)

## Dependencies
- Jason 3.3.0 (multi-agent framework)
- Local JAR files in `lib/` directory
- Gradle build system with Shadow plugin