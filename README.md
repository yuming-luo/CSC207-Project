# Project Name

## Team Information

### Team Members
- Theint Thin Zar Thu
- Onyx Chavanond
- Melody Luo
- Rolly Gao

---

## Project Description

### Domain
Productivity

Inspired by the "study until I finish this drink" concept, this application allows user to select a drink and set a timer. The drink will gradually decrease until the timer ends. The background of the timer will change according to the weather so that user can keep track of the weather outside when they are indoors. This application aims to increase productivity of users.

---

## User Stories

### User Story 1
As a user, I want to be able to set a timer and select a drink. The drink will decrease as the timer starts. This will provide a visualization of my progress which will help increase my productivity.

### User Story 2
As a user, I want to set a study-time goal and monitor my progress so I can accomplish my study goals.

### User Story 3
As a user, I want to be able to view my past study statistics so I can keep track of my productivity.

### User Story 4
As a user, I want the background to change according to the weather of my chosen city, so I have a personalized study environment.

### User Story 5
As a user, I want to be able to create and login to my account so that I can keep track of my study history and study goals.

### User Story 6
As a user, I want to view my schedule stored in external calendar so I can plan my study sessions.

### User Story 7
As a user, I want to be able to add other users as friends so that I can motivate myself to study.

### User Story 8
As a user, I want to be able to view what music my friends are listening to so that I can connect with my friends while studying.

---

## Use Cases

### Use Case 1
Name: Study Timer

Primary actor: User starting study session

Preconditions: 
- Timer hasn't started

Trigger: 
- The student sets timer, selects drinks and starts timer

Success outcome: Study session finishes and is recorded into study history

Main success scenario: 
1. User sets duration of their study
2. User selects a drink from a menu of drinks
3. User click starts
4. Drink decreases relative to timer
5. Timer reaches zero
6. Study session recorded into history

Extensions: 
- Invalid time: prompt user to set time again
- Pause: User pauses the time and animation. Pause time lasts for 15 minutes, and user must choose to resume their study session within this time or let the pause time out.
- Resume: User restarts the timer after pausing
- Early termination: User ends the study session before set time and session is recorded as interrupted
- Pause timeout: User chooses to pause study session and the pause timer runs out so the study session automatically terminates and saves
### Use Case 2
Name: Study goal

Primary actor: User setting/viewing goals

Preconditions:
- Application running

Trigger: 
- User opens daily goal section

Success outcome: Progress of daily goal completion is displayed

Main success scenario:
1. User opens daily goal section
2. User enters daily or weekly target number of study hours
3. System validates input
4. System saves input
5. System retrieves record of study session
6. System calculates progress towards goal
7. System displays progress to user

Extensions:
- Invalid input: prompt user to input again
- Edit goal: user changes the target
- Completed goal: user reaches the goal
### Use Case 3
Name: Study history and statistics

Primary actor: User viewing the study history

Preconditions: 
- Application running

Trigger: 
- User opens the Study History screen.

Success outcome: User can review saved study sessions and their study patterns.

Main success scenario:
1. User opens the Study History screen.
2. System retrieves previously saved study sessions.
3. System displays session dates, durations, and completion statuses.
4. User selects a date range.
5. System filters the session records.
6. System calculates and shows statistics such as total focus time and completed session count.
7. System displays the results in a clean way, such as a simple chart.

Extensions:
- No saved sessions: System displays an empty message.
- No matching dates: System indicates that no records match the selected filter.
- Data loading failure: System displays an error message.

### Use Case 4
Name: Weather-based Study Environment

Primary actor: User

Preconditions: 
- Application running

Trigger: 
- User enters or selects a city and requests a weather update.

Success outcome: System displays weather information and related background.

Main success scenario:
1. User inputs a city. 
2. System finds geographic coordinates of the city.
3. System sends a request to an external weather API.
4. System receives and interprets the weather information.
5. System categorizes the weather into "sunny", "cloudy", "rainy" and "snowy".
6. Application updates the background to match the weather conditions.
7. Application displays the weather description and temperature.

Extensions:
- Invalid city: System asks the user to enter another location.
- API unavailable: System keeps a default background and displays an error message.
- Unexpected weather: System uses a neutral background.
- Slow API response: The timer remains responsive while weather data is loading.

### Use Case 5
Name: Authentication

Primary actor: User (new or returning)

Preconditions:
- User is not currently logged in
- User is on the authentication screen
  Trigger:
- The user submits their credentials to sign up or log in
  Success outcome: User is authenticated and can access their saved study history and study goals

Main success scenario:
1. User opens the authentication screen
2. User chooses to log in
3. User enters their username/email and password
4. User clicks log in
5. System verifies the credentials
6. System loads the user's study history and study goals
7. User is taken to the home screen
   Extensions:
- New user (create account): User chooses sign up instead of log in, enters a username/email and password, and confirms the password. System validates the details, creates the account, and logs the user in with an empty study history and no study goals
- Missing fields: System highlights the empty fields and prompts the user to fill them in
- Invalid email or username: System displays an error and asks the user to enter a valid one
- Weak password: System explains the password requirements and prompts the user to choose a new password
- Passwords do not match: System displays an error and prompts the user to re-enter the confirmation
- Account already exists: During sign up, system informs the user and offers to take them to the login screen
- Incorrect credentials: During login, system displays an error and prompts the user to try again
- Account not found: During login, system informs the user and offers to take them to the sign-up screen
- Connection failure: System displays an error and the user can retry
- Log out: User ends their session and is returned to the authentication screen, and their data is saved to their account

### Use Case 6
Name: View External Calendar Schedule

Primary actor: Logged-in user

Preconditions:
- User is logged in
- User has an account with an external calendar service
  Trigger:
- The user opens the schedule view
  Success outcome: User sees their external calendar events and can use them to decide when to schedule study sessions

Main success scenario:
1. User navigates to the schedule view
2. User clicks connect calendar
3. System redirects the user to the external calendar service to sign in and grant read access
4. User approves access
5. System retrieves the user's calendar events
6. System displays the events in the schedule view
7. User reviews their free and busy times to plan a study session
   Extensions:
- Already connected: System skips the authorization steps and loads the events directly
- Access denied: User declines permission, so the system displays a message explaining that the schedule cannot be shown without access
- No events: System displays an empty schedule and indicates the user is free
- Change date range: User switches between day, week, or month views and the system reloads the events
- Refresh: User manually refreshes the schedule to retrieve the latest events
- Expired authorization: System prompts the user to reconnect their calendar account
- Connection failure: System displays an error and shows the last retrieved schedule if available
- Disconnect: User removes the calendar connection and stored events are cleared

### Use Case 7
Name: Add Friend

Primary actor: Logged-in user sending a friend request

Preconditions:
- User is logged in
- The user they want to add has an account

Trigger:
- The user searches for another user and clicks add friend

Success outcome: The other user accepts the request and both users appear in each other's friends list

Main success scenario:
1. User opens the friends screen
2. User searches for another user by username or email
3. System displays the matching user
4. User clicks add friend
5. System sends a friend request to the other user
6. The other user receives the request and accepts it
7. System adds each user to the other's friends list
8. User sees the new friend in their friends list

Extensions:
- No match: System informs the user that no account was found and prompts them to search again
- Adding self: System displays an error and prevents the request
- Already friends: System informs the user and does not send another request
- Request already pending: System informs the user that a request has already been sent
- Request declined: The other user declines and no friendship is created
- Cancel request: User withdraws a pending request before it is accepted
- Remove friend: User removes an existing friend and both users are removed from each other's friends lists
- Connection failure: System displays an error and the request is not sent

### Use Case 8
Name: View Friends' Music

Primary actor: Logged-in user

Preconditions:
- User is logged in
- User has at least one friend
- Friends have connected their music account and enabled sharing

Trigger:
- The user opens the friends activity view

Success outcome: User sees the song each friend is currently listening to

Main success scenario:
1. User opens the friends screen
2. System retrieves the current listening status of each friend
3. System displays each friend's current song and artist next to their name
4. User browses what their friends are listening to
5. System updates the displayed songs as friends' listening changes

Extensions:
- No friends: System displays a message prompting the user to add friends
- Friend not listening: System shows the friend as not currently listening to anything
- Friend has not connected a music account: System shows no music information for that friend
- Friend has disabled sharing: System hides that friend's music activity
- Refresh: User manually refreshes to retrieve the latest listening status
- Connection failure: System displays an error and shows the last known listening status if available
---

## Minimal Viable Product (MVP)

| Team Member | MVP Use Case |
|-------------|--------------|
| Theint Thin Zar Thu | Study Goals |
| Onyx | Weather-based Environment |
| Melody Luo | Study Timer |
| Rolly Gao | Study Analytics |

## Other Use Cases
| Team Member | Use Case |
|-------------|--------------|
| Theint Thin Zar Thu | Friend Request + Calendar |
| Onyx | Calendar |
| Melody Luo | Friend Music Viewing |
| Rolly Gao | Authentication |

---

## Entities

#### Entity 1: CalendarEvent
Stores required data relating to an event in calendar.

Attributes:
* boolean allDay
* boolean editable
* boolean deletable
* String eventId
* String calendarId
* String title
* String description
* ZonedDateTime startTime
* ZonedDateTime endTime
#### Entity 2: DailyStudyGoalResult
Stores data about progress of a daily goal on a specific date.

Attributes:
* LocalDate date
* int targetMinutes
* int completedMinutes
#### Entity 3: FriendRequest
Stores data about a friend request that the user makes.

Attributes:
* UUID requestId
* String sender
* String receiver
* Status status
#### Entity 4: StudyGoal
Stores data relating to a study goal that user makes.

Attributes:
* GoalType goalType
* targetMinutes
#### Entity 5: StudyGoalProgress
Stores data relating to the progress user is making towards a study goal.

Attributes:
* StudyGoal goal
* int completedMinutes
#### Entity 6: StudyStreak
Stores data relating to user's current and longest study streak.

Attributes:
* currentStreak
* int longestStreak
#### Entity 7: User
Stores data relating to each user's account.

Attributes:
* String username
* String password
#### Entity 9: Weather
Stores required data about a specific weather.

Attributes:
* int Code
* String Condition
* int is_day
* String image


---

## API Usage

### API Name: Weather API

**Documentation:** https://www.weatherapi.com/docs/

Example call: Current Weather London

{ "location": { "name": "London", "region": "City of London, Greater London", "country": "United Kingdom", "lat": 51.5171, 
"lon": -0.1062, "tz_id": "Europe/London", "localtime_epoch": 1794846341, "localtime": "2026-11-16 16:25" }, 
"current": { "last_updated_epoch": 1794845700, "last_updated": "2026-11-16 16:15", "temp_c": 6, "temp_f": 42.8, "is_day": 0, 
"condition": { "text": "Partly Cloudy", "icon": "//cdn.weatherapi.com/weather/64x64/night/116.png", "code": 1003 }, 
"wind_mph": 2.2, "wind_degree": 279, "pressure_mb": 1005, "precip_mm": 0, "humidity": 70, "cloud": 26, "feelslike_c": 3.6, 
"windchill_c": 6, "heatindex_c": 6, "vis_miles": 6, "uv": 0, "gust_mph": 6.4, "will_it_rain": 0, "chance_of_rain": 8, 
"will_it_snow": 0, "chance_of_snow": 0 } }

**How it is used in the program:** We used Weather api to get the current weather in the city that the user selects and
updates the background of the timer accordingly.


### API Name: Google Calendar API

**Documentation:** https://developers.google.com/workspace/calendar/api/guides/overview

**How it is used in the program:** We used Google Calendar API to access user's Google Calendar
with authorization to get and write events into user's existing schedule.

### API Name: Supabase API

**Documentation:** https://supabase.com/docs

**How it is used in the program:** We used Supabase to store all data including user account, study goals, study history
and friend request.

### API Name: Spotify API

**Documentation:**

**How it is used in the program:**

---

## Design Diagrams
### UI Design

We created our UI mock-up on Figma: https://www.figma.com/design/YSTlU7VrgzNDMusT0dzmcn/Study-Nook?node-id=1-2&t=zdmx0CAQMoOZQGze-1
### UML Class Diagram


### Sequence Diagrams

---

## How to Run

Configure API key and path to credentials file into environmental variables of [Launcher](src/main/java/app/Launcher.java)
file with these variable names:

`key="..." ; STUDYNOOK_GOOGLE_CREDENTIALS = "path to file"`

Run [Launcher](src/main/java/app/Launcher.java).

---

## Notes
