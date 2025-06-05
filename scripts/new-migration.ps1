<#
.SYNOPSIS
    Creates a new Flyway migration SQL file with a timestamp-based version.
.DESCRIPTION
    This script generates a new .sql file in the standard Flyway migration directory
    (src/main/resources/db/migration relative to the project root, assuming this script
    is in a 'scripts' directory at the project root).
    The filename will be V<YYYYMMDDHHMMSS>_migration.sql.
    The provided description will be used for comments within the file.
.PARAMETER Description
    A mandatory description for the migration's purpose (e.g., "create_users_table", "add_email_to_parcelas").
    This description is used in comments INSIDE the generated file.
.EXAMPLE
    .\new-migration.ps1 -Description "Create audit log table"
    Generates: V20250604155000_migration.sql (timestamp will vary)
    And the file will contain "-- Purpose: Create audit log table"
.EXAMPLE
    .\new-migration.ps1 "Add status to orders"
    Generates: V20250604155100_migration.sql
    And the file will contain "-- Purpose: Add status to orders"
#>
param (
    [Parameter(Mandatory=$true)]
    [string]$Description
)

# --- Configuration ---
# Relative path from this script's location to the Flyway migrations directory
$migrationsRelativePath = "..\src\main\resources\db\migration"
# --- End Configuration ---

# Get current timestamp for the version
$timestampVersion = Get-Date -Format "yyyyMMddHHmmss"

# Construct the filename as per your new request
$fileName = "V${timestampVersion}__migration.sql"

# Determine the full path to the migrations directory
# $PSScriptRoot is the directory where the script itself is located
$migrationsDirectory = Join-Path -Path $PSScriptRoot -ChildPath $migrationsRelativePath | Resolve-Path -ErrorAction SilentlyContinue

if (-not $migrationsDirectory) {
    Write-Host "Migrations directory not found at calculated path. Attempting to create relative to script."
    # Fallback or alternative logic if Resolve-Path fails due to ..\
    $projectRootGuess = (Resolve-Path (Join-Path -Path $PSScriptRoot -ChildPath "..\")).Path
    $migrationsDirectoryPath = Join-Path -Path $projectRootGuess -ChildPath "src\main\resources\db\migration"

    if (-not (Test-Path $migrationsDirectoryPath)) {
        Write-Host "Creating migrations directory: $migrationsDirectoryPath"
        New-Item -ItemType Directory -Path $migrationsDirectoryPath -Force | Out-Null
    }
    $migrationsDirectory = $migrationsDirectoryPath
} elseif (-not (Test-Path $migrationsDirectory)) {
    Write-Host "Creating migrations directory: $migrationsDirectory"
    New-Item -ItemType Directory -Path $migrationsDirectory -Force | Out-Null
}

$fullFilePath = Join-Path -Path $migrationsDirectory -ChildPath $fileName

# Get current datetime for comments in the file
$creationDateTime = Get-Date -Format "yyyy-MM-dd HH:mm:ss"

# Boilerplate content for the SQL file
# The $Description parameter is now used for the "-- Purpose:" line
$boilerplate = @"
-- Flyway VFS Migration
-- Migration: ${fileName}
-- Created at: ${creationDateTime}

-- Purpose: ${Description}  # User-provided description goes here


-- Uncomment and modify for CREATE TABLE:
/*
CREATE TABLE your_table_name (
    id UUID PRIMARY KEY,
    column_name VARCHAR(255) NOT NULL,
    -- ... other columns
    fecha_creacion TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    fecha_actualizacion TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

-- Optional: Create an index
-- CREATE INDEX idx_your_table_name_column ON your_table_name (column_name);
*/


-- Uncomment and modify for ALTER TABLE:
/*
ALTER TABLE existing_table_name
    ADD COLUMN new_column_name VARCHAR(100) NULL;

-- ALTER TABLE existing_table_name
--     DROP COLUMN old_column_name;

-- ALTER TABLE existing_table_name
--     ALTER COLUMN existing_column TYPE VARCHAR(255);
*/


-- Uncomment and modify for INSERT DATA (often used for seeding reference data or in repeatable migrations):
/*
INSERT INTO your_table_name (id, column_name) VALUES
(gen_random_uuid(), 'Sample Data 1'),
(gen_random_uuid(), 'Sample Data 2');
*/


-- Add your migration SQL statements below this line:


"@

# Create the new migration file with the boilerplate content
try {
    Set-Content -Path $fullFilePath -Value $boilerplate -Encoding UTF8 -ErrorAction Stop
    Write-Host "Successfully created migration file: $fullFilePath"
}
catch {
    Write-Error "Error creating migration file: $($_.Exception.Message)"
}