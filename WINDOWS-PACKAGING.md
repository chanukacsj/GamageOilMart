# Windows portable package

Run `package-windows.ps1` on Windows with Maven and a full JDK 17 or newer installed. It builds the application and creates:

- `dist/GamageOilMart/GamageOilMart.exe` — Windows launcher with a private Java runtime.
- `dist/GamageOilMart-Windows-x64.zip` — the complete portable app image to copy to another PC.

Copy the ZIP (not just the EXE) to the other Windows x64 PC, extract the entire folder, then run `GamageOilMart.exe`.

## Database prerequisite

This application connects to MySQL at `localhost:3306` using the values in `src/main/resources/application.properties`. The other PC must have MySQL Server installed and running, and it must have the required database/data. The app can create its database and tables, but it does not install MySQL or transfer existing records. Update the connection settings before packaging if the other PC uses different MySQL credentials.
