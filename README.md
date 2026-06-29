# Galaxy Shooter

A Java 2D arcade-style space shooter game built with Swing. The game features player movement, shooting, enemy waves, score tracking, lives, explosions, pause/restart controls, and simple background music.

## Features
- Move the spaceship with keyboard controls
- Shoot bullets at incoming enemies
- Destroy enemies to increase your score
- Lose lives when enemies collide with the player
- Use a special blast ability to clear enemies
- Start, pause, restart, and game over screens
- Animated background stars and planets

## Controls
- W / Up Arrow: move up
- S / Down Arrow: move down
- A / Left Arrow: move left
- D / Right Arrow: move right
- Space: shoot
- P: pause/resume
- R: restart

## Run the game
From the project folder, run:

```bash
javac src/*.java
java -cp src SpaceShooter
```

## Project structure
- src/SpaceShooter.java - entry point
- src/GameFrame.java - main window
- src/GamePanel.java - game logic and rendering

