# Contributing

Bug reports, ideas and pull requests are welcome.

## Set up

You need JDK 21 or newer. Maven is downloaded by the wrapper.

```bash
git clone https://github.com/Thunderslap999/Hostel_OS.git
cd Hostel_OS/hostelallocation
./mvnw javafx:run     # Windows: .\mvnw javafx:run
./mvnw test
```

## Make a change

1. Open an issue first if the change is large.
2. Create a branch from `main`.
3. Keep to the structure: SQL only in `Database`, screens in the `*View` classes, allocation logic in `AllocationEngine`.
4. Add a test for any change to rules, validation or data handling.
5. Add a line under an `Unreleased` heading in [CHANGELOG.md](CHANGELOG.md).
6. Open a pull request. GitHub runs the tests on Windows and Linux.

## Add a housing rule

Write a class that implements `AllocationRule` in `AllocationRules.java`, then add it to the default list in `AllocationEngine`. Smart Allocation and Room Swap both use it from then on.

Never commit `hostel.db` or real student data.
