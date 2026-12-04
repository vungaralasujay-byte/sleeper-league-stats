# Sleeper League Stats Site

## What this is
A Java program that pulls data from my Sleeper fantasy football league and generates a stats website for my league (10 teams, PPR). The site gets hosted free on GitHub Pages so everyone in the league can see it.

This is a portfolio project for internship applications (SWE and EE roles), so it needs to be clean, readable, and something I can explain in an interview.

## About me
- Freshman at SJSU, Electrical Engineering major, CS minor
- I know Java, C, and C++
- New to APIs, JSON, Maven/Gradle, and GitHub Pages

## How to work with me
- Go one milestone at a time. Don't build ahead.
- Explain what new code does in plain language, especially anything I haven't seen before (HTTP requests, JSON parsing, build tools).
- For the two core algorithms (all-play rankings and optimal lineup), let me try writing them first. Give hints, then review my code. Don't just write them for me.
- Ask before adding any new dependency.
- Keep code simple over clever. Short methods, clear names, comments where the logic isn't obvious.
- Commit after each milestone with a clear message.
- Everything must be free. No paid services or API keys.

## Config
- League ID: `1389738459958091776` (league "Ninds") (find it in the Sleeper league URL: sleeper.com/leagues/<league_id>)
- Season: 2026
- Put the league ID and season in a config file (e.g. `config.properties`), not hardcoded.

## Tech stack
- Java 17+ with the built-in `java.net.http.HttpClient`
- Gson for JSON parsing
- Maven (or Gradle if you think it's simpler for a beginner; explain the choice)
- Output: static HTML/CSS files written to `/docs` so GitHub Pages can serve them

## Sleeper API
- Base URL: `https://api.sleeper.app/v1`
- Read-only, free, no API key needed
- Stay under 1,000 calls per minute
- Useful endpoints:
  - `GET /league/{league_id}` (settings, scoring, `roster_positions`)
  - `GET /league/{league_id}/users` (display names)
  - `GET /league/{league_id}/rosters` (maps `roster_id` to `owner_id`)
  - `GET /league/{league_id}/matchups/{week}` (weekly points, starters, bench)
  - `GET /league/{league_id}/transactions/{week}` (trades, waivers)
  - `GET /state/nfl` (current week)
  - `GET /players/nfl` (all players with positions; this file is large, so fetch once and cache it to disk instead of calling it every run)
- Before writing parsing code, fetch real responses and look at the actual JSON fields. Don't assume field names.

## Milestones

### 1. Setup and first API call
- Create the project, add Gson, set up `.gitignore`
- Fetch the league and print the league name plus every team's display name
- Done when: `mvn` (or equivalent) runs it with one command and the names match the Sleeper app

### 2. Weekly recap
- For a given week: highest score, lowest score, biggest blowout, closest game
- Done when: numbers match the Sleeper app for at least two past weeks

### 3. All-play power rankings (I write the core logic)
- For each week, compare every team's score against every other team's score that week
- Total up all-play wins/losses across the season and rank teams by all-play win %
- Show actual record next to all-play record so you can see who's lucky or unlucky

### 4. Points left on bench (I write the core logic)
- For each team each week, build the best possible lineup from their roster using the league's `roster_positions` (handle FLEX and any other flex slots the league uses)
- Points left on bench = optimal lineup points minus actual points
- Season totals and the single worst week

### 5. Trade tracker
- List every trade with who gave and got which players
- Show points each side's players scored for their new team after the trade

### 6. Website
- Generate a simple, mobile-friendly HTML site in `/docs`: home page plus one page per feature
- Set up GitHub Pages from the `/docs` folder
- Add a "last updated" timestamp

### 7. README
- What it does, screenshot of the site, link to the live page, how to run it
- A short "what was hard and how I solved it" section
- I'll help write this so it sounds like me

## Out of scope for now
- Automatic updates (maybe later with a free GitHub Actions schedule)
- Any login, database, or backend server
