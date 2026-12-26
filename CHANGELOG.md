# Changelog

Notable changes to DIU Hostel OS. The format follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and versions follow [Semantic Versioning](https://semver.org/).

## [1.1.0] - 2026-12-27

### Added
- Smart Allocation preview, senior priority, best-fit room choice and a reason for every student who is not placed
- Search and filters for students, rooms and allocations
- Room maintenance mode, a list of who lives in a room, and safe deletion of rooms and students
- Checkout history, notice deletion, and CSV exports for the student register and room occupancy
- Dashboard with bed capacity, waiting list, monthly trend and occupancy per hall, all from live data
- Admin account management, password change and one-click database backup
- Eight colour themes in dark and light pairs, with animations that can be turned off
- 42 automated tests and a runnable jar

### Changed
- Redesigned the whole interface
- Moved the allocation algorithm into `AllocationEngine`, with one `AllocationRule` class per housing rule
- Only a signed-in admin can create another admin

### Fixed
- Checked-out students were given a room again by the next allocation run
- Saving the profile with an empty password box reset the password to `1234`
- Room swaps could move a student into a hall for the opposite gender
- Duplicate student IDs and room numbers were reported as saved

### Security
- Removed the hard-coded admin login
- Passwords are stored as salted PBKDF2 hashes; older accounts are upgraded at their next login
- Five failed logins lock the form for 30 seconds

## [1.0.0] - 2026-08-15

- First version: student and room records, automatic allocation, room swap, checkout, notice board and CSV export

[1.1.0]: https://github.com/Thunderslap999/Hostel_OS/releases/tag/v1.1.0
[1.0.0]: https://github.com/Thunderslap999/Hostel_OS/tree/419ae22
