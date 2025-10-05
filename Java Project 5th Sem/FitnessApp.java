// FitnessApp.java - VERY Advanced Code in a Single File

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.time.LocalDate; // For logging workout dates
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.InputMismatchException;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Scanner;

// Main public class that runs the application
public class FitnessApp {

    // File paths
    private static final String USER_FILE_PATH = "users.csv";
    private static final String WORKOUT_FILE_PATH = "workouts.csv";

    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);
        FitnessManager manager = new FitnessManager(USER_FILE_PATH, WORKOUT_FILE_PATH);
        CaloriePredictor predictor = new CaloriePredictor();

        int choice;
        do {
            System.out.println("\n--- Fitness Tracker Main Menu ---");
            System.out.println("1. Add New User Profile");
            System.out.println("2. Update Existing User Profile"); // New feature
            System.out.println("3. View All User Profiles"); // New feature
            System.out.println("4. Estimate & Log Calories for a Workout"); // Enhanced
            System.out.println("5. View User's Workout History"); // New feature
            System.out.println("6. Calculate Daily Calorie Needs (BMR/TDEE)"); // New feature
            System.out.println("7. Exit");
            System.out.print("Enter your choice: ");

            try {
                choice = scanner.nextInt();
                scanner.nextLine(); // Consume newline
            } catch (InputMismatchException e) {
                System.out.println("Invalid input. Please enter a number (1-7).");
                scanner.nextLine(); // Clear invalid input
                choice = 0; // Set to invalid choice to loop again
            }

            switch (choice) {
                case 1:
                    addNewUser(scanner, manager);
                    break;
                case 2:
                    updateUser(scanner, manager);
                    break;
                case 3:
                    manager.displayAllUsers();
                    break;
                case 4:
                    estimateAndLogWorkout(scanner, manager, predictor);
                    break;
                case 5:
                    viewWorkoutHistory(scanner, manager);
                    break;
                case 6:
                    calculateDailyCalorieNeeds(scanner, manager, predictor);
                    break;
                case 7:
                    System.out.println("Exiting the application. Stay fit!");
                    break;
                default:
                    if(choice != 0) { // Avoid double message for InputMismatch
                        System.out.println("Invalid choice. Please try again.");
                    }
            }
        } while (choice != 7);
        
        scanner.close();
    }

    private static void addNewUser(Scanner scanner, FitnessManager manager) {
        System.out.print("Enter User ID: ");
        String userId = scanner.nextLine();
        
        if (userId.trim().isEmpty()) {
            System.out.println("User ID cannot be empty.");
            return;
        }

        String gender = "";
        while (!gender.equalsIgnoreCase("Male") && !gender.equalsIgnoreCase("Female")) {
            System.out.print("Enter Gender (Male/Female): ");
            gender = scanner.nextLine();
        }

        int age = getIntInput(scanner, "Enter Age (years): ", 1, 120);
        if (age == -1) return; 

        double height = getDoubleInput(scanner, "Enter Height (cm): ", 50, 250);
        if (height == -1) return;

        double weight = getDoubleInput(scanner, "Enter Weight (kg): ", 10, 300);
        if (weight == -1) return;

        UserProfile newUser = new UserProfile(userId, gender, age, height, weight);
        manager.addUser(newUser);
    }

    private static void updateUser(Scanner scanner, FitnessManager manager) {
        System.out.print("Enter User ID to update: ");
        String userId = scanner.nextLine();
        UserProfile user = manager.getUser(userId);

        if (user == null) {
            System.out.println("User not found!");
            return;
        }

        System.out.println("Updating profile for " + user.getUserId() + " (Leave blank to keep current value)");

        String newGender = "";
        while (true) {
            System.out.printf("Current Gender: %s. Enter new Gender (Male/Female): ", user.getGender());
            newGender = scanner.nextLine();
            if (newGender.trim().isEmpty()) { // Keep current
                newGender = user.getGender();
                break;
            }
            if (newGender.equalsIgnoreCase("Male") || newGender.equalsIgnoreCase("Female")) {
                break;
            }
            System.out.println("Invalid gender. Please enter Male or Female.");
        }
        user.setGender(newGender);

        int newAge = getIntInput(scanner, String.format("Current Age: %d. Enter new Age (years): ", user.getAge()), 1, 120, true);
        if (newAge != -1) user.setAge(newAge);

        double newHeight = getDoubleInput(scanner, String.format("Current Height: %.2f cm. Enter new Height (cm): ", user.getHeightCm()), 50, 250, true);
        if (newHeight != -1) user.setHeightCm(newHeight);

        double newWeight = getDoubleInput(scanner, String.format("Current Weight: %.2f kg. Enter new Weight (kg): ", user.getWeightKg()), 10, 300, true);
        if (newWeight != -1) user.setWeightKg(newWeight);
        
        manager.updateUserInFile(user); // Save changes to file
        System.out.println("User '" + user.getUserId() + "' updated successfully.");
    }

    private static void estimateAndLogWorkout(Scanner scanner, FitnessManager manager, CaloriePredictor predictor) {
        System.out.print("Enter User ID for workout session: ");
        String sessionUserId = scanner.nextLine();
        
        UserProfile user = manager.getUser(sessionUserId);

        if (user == null) {
            System.out.println("User not found! Please add the user first.");
            return;
        }

        int duration = getIntInput(scanner, "Enter Workout Duration (in minutes): ", 1, 300);
        if (duration == -1) return;

        double heartRate = getDoubleInput(scanner, "Enter Average Heart Rate during workout (BPM): ", 40, 220);
        if (heartRate == -1) return;

        String activityType = "";
        System.out.print("Enter Activity Type (e.g., Running, Cycling, Weightlifting): ");
        activityType = scanner.nextLine();
        if(activityType.trim().isEmpty()) activityType = "Unspecified Activity";

        double predictedCalories = predictor.predictWorkoutCalories(
            user.getGender(), 
            user.getAge(), 
            user.getWeightKg(), 
            user.getHeightCm(), // Using height now
            duration, 
            heartRate,
            activityType // Pass activity type for potential MET adjustments
        );

        System.out.println("\n-------------------------------------");
        System.out.printf("User: %s\n", user.getUserId());
        System.out.printf("Activity: %s\n", activityType);
        System.out.printf("Duration: %d minutes\n", duration);
        System.out.printf("🔥 Estimated Calories Burned: %.2f kcal\n", predictedCalories);
        System.out.println("-------------------------------------");

        // Log the workout
        manager.logWorkout(sessionUserId, LocalDate.now(), activityType, duration, predictedCalories);
        System.out.println("Workout logged successfully!");
    }

    private static void viewWorkoutHistory(Scanner scanner, FitnessManager manager) {
        System.out.print("Enter User ID to view workout history: ");
        String userId = scanner.nextLine();
        if (manager.getUser(userId) == null) {
            System.out.println("User not found!");
            return;
        }
        manager.displayUserWorkouts(userId);
    }

    private static void calculateDailyCalorieNeeds(Scanner scanner, FitnessManager manager, CaloriePredictor predictor) {
        System.out.print("Enter User ID for Daily Calorie Needs: ");
        String userId = scanner.nextLine();
        UserProfile user = manager.getUser(userId);

        if (user == null) {
            System.out.println("User not found! Please add the user first.");
            return;
        }

        System.out.println("\n--- Activity Level for TDEE ---");
        System.out.println("1. Sedentary (little or no exercise)");
        System.out.println("2. Lightly active (light exercise/sports 1-3 days/week)");
        System.out.println("3. Moderately active (moderate exercise/sports 3-5 days/week)");
        System.out.println("4. Very active (hard exercise/sports 6-7 days/week)");
        System.out.println("5. Extra active (very hard exercise/physical job)");
        int activityChoice = getIntInput(scanner, "Select activity level (1-5): ", 1, 5);
        if (activityChoice == -1) return;

        double bmr = predictor.calculateBMR(user.getGender(), user.getAge(), user.getHeightCm(), user.getWeightKg());
        double tdee = predictor.calculateTDEE(bmr, activityChoice);

        System.out.println("\n-------------------------------------");
        System.out.printf("User: %s\n", user.getUserId());
        System.out.printf("Basal Metabolic Rate (BMR): %.2f kcal/day (Calories burned at rest)\n", bmr);
        System.out.printf("Total Daily Energy Expenditure (TDEE): %.2f kcal/day (Total daily calorie needs)\n", tdee);
        System.out.println("-------------------------------------");
    }

    // --- Input Helper Methods ---
    private static int getIntInput(Scanner scanner, String prompt, int min, int max) {
        return getIntInput(scanner, prompt, min, max, false);
    }

    private static int getIntInput(Scanner scanner, String prompt, int min, int max, boolean allowBlank) {
        int value = -1;
        while (true) {
            System.out.print(prompt);
            String input = scanner.nextLine();
            if (allowBlank && input.trim().isEmpty()) {
                return -1; // Indicate that blank was allowed and entered
            }
            try {
                value = Integer.parseInt(input);
                if (value >= min && value <= max) {
                    return value;
                } else {
                    System.out.printf("Input must be between %d and %d. Please try again.\n", min, max);
                }
            } catch (NumberFormatException e) {
                System.out.println("Invalid input. Please enter a whole number.");
            }
        }
    }

    private static double getDoubleInput(Scanner scanner, String prompt, double min, double max) {
        return getDoubleInput(scanner, prompt, min, max, false);
    }

    private static double getDoubleInput(Scanner scanner, String prompt, double min, double max, boolean allowBlank) {
        double value = -1.0;
        while (true) {
            System.out.print(prompt);
            String input = scanner.nextLine();
            if (allowBlank && input.trim().isEmpty()) {
                return -1.0; // Indicate that blank was allowed and entered
            }
            try {
                value = Double.parseDouble(input);
                if (value >= min && value <= max) {
                    return value;
                } else {
                    System.out.printf("Input must be between %.1f and %.1f. Please try again.\n", min, max);
                }
            } catch (NumberFormatException e) {
                System.out.println("Invalid input. Please enter a number.");
            }
        }
    }
}

// Helper class for User Profile
class UserProfile {
    private String userId;
    private String gender; // Male/Female
    private int age;
    private double heightCm;
    private double weightKg;

    public UserProfile(String userId, String gender, int age, double heightCm, double weightKg) {
        this.userId = userId;
        this.gender = gender;
        this.age = age;
        this.heightCm = heightCm;
        this.weightKg = weightKg;
    }

    // --- Getters ---
    public String getUserId() { return userId; }
    public String getGender() { return gender; }
    public int getAge() { return age; }
    public double getHeightCm() { return heightCm; }
    public double getWeightKg() { return weightKg; }

    // --- Setters (for updating profile) ---
    public void setGender(String gender) { this.gender = gender; }
    public void setAge(int age) { this.age = age; }
    public void setHeightCm(double heightCm) { this.heightCm = heightCm; }
    public void setWeightKg(double weightKg) { this.weightKg = weightKg; }

    public String toCsvString() {
        return String.join(",", 
            userId, 
            gender, 
            String.valueOf(age), 
            String.valueOf(heightCm), 
            String.valueOf(weightKg)
        );
    }

    public static UserProfile fromCsvString(String csvLine) {
        String[] parts = csvLine.split(",");
        if (parts.length == 5) {
            try {
                String userId = parts[0];
                String gender = parts[1];
                int age = Integer.parseInt(parts[2]);
                double height = Double.parseDouble(parts[3]);
                double weight = Double.parseDouble(parts[4]);
                return new UserProfile(userId, gender, age, height, weight);
            } catch (NumberFormatException e) {
                System.err.println("Error parsing user data from CSV: " + csvLine + " -> " + e.getMessage());
                return null;
            }
        }
        return null;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        UserProfile that = (UserProfile) o;
        return Objects.equals(userId, that.userId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(userId);
    }
}

// Helper class for Workout Log Entry
class WorkoutEntry {
    private String userId;
    private LocalDate date;
    private String activityType;
    private int durationMinutes;
    private double caloriesBurned;

    public WorkoutEntry(String userId, LocalDate date, String activityType, int durationMinutes, double caloriesBurned) {
        this.userId = userId;
        this.date = date;
        this.activityType = activityType;
        this.durationMinutes = durationMinutes;
        this.caloriesBurned = caloriesBurned;
    }

    // Getters
    public String getUserId() { return userId; }
    public LocalDate getDate() { return date; }
    public String getActivityType() { return activityType; }
    public int getDurationMinutes() { return durationMinutes; }
    public double getCaloriesBurned() { return caloriesBurned; }

    public String toCsvString() {
        return String.join(",", 
            userId, 
            date.toString(), 
            activityType, 
            String.valueOf(durationMinutes), 
            String.valueOf(caloriesBurned)
        );
    }

    public static WorkoutEntry fromCsvString(String csvLine) {
        String[] parts = csvLine.split(",");
        if (parts.length == 5) {
            try {
                String userId = parts[0];
                LocalDate date = LocalDate.parse(parts[1]);
                String activityType = parts[2];
                int duration = Integer.parseInt(parts[3]);
                double calories = Double.parseDouble(parts[4]);
                return new WorkoutEntry(userId, date, activityType, duration, calories);
            } catch (NumberFormatException | DateTimeParseException e) {
                System.err.println("Error parsing workout data from CSV: " + csvLine + " -> " + e.getMessage());
                return null;
            }
        }
        return null;
    }
}

// Helper class for managing users, workouts, and file IO
class FitnessManager {
    private Map<String, UserProfile> users;
    private List<WorkoutEntry> workouts; // Stores all workout logs
    private String userFilePath;
    private String workoutFilePath;

    public FitnessManager(String userFilePath, String workoutFilePath) {
        this.users = new HashMap<>();
        this.workouts = new ArrayList<>();
        this.userFilePath = userFilePath;
        this.workoutFilePath = workoutFilePath;
        loadUsersFromFile(); // Load existing users at startup
        loadWorkoutsFromFile(); // Load existing workouts at startup
    }

    private void ensureFileExists(String filePath) {
        try {
            java.io.File file = new java.io.File(filePath);
            if (!file.exists()) {
                file.createNewFile();
                System.out.println("Created new file: " + filePath);
            }
        } catch (IOException e) {
            System.err.println("Error ensuring file exists: " + filePath + " -> " + e.getMessage());
        }
    }

    private void loadUsersFromFile() {
        ensureFileExists(userFilePath);
        try (BufferedReader reader = new BufferedReader(new FileReader(userFilePath))) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.trim().isEmpty()) continue;
                UserProfile user = UserProfile.fromCsvString(line);
                if (user != null) {
                    users.put(user.getUserId(), user);
                }
            }
            System.out.println("Loaded " + users.size() + " user profiles from " + userFilePath);
        } catch (IOException e) {
            System.err.println("Error reading user file: " + e.getMessage());
        }
    }

    private void loadWorkoutsFromFile() {
        ensureFileExists(workoutFilePath);
        try (BufferedReader reader = new BufferedReader(new FileReader(workoutFilePath))) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.trim().isEmpty()) continue;
                WorkoutEntry workout = WorkoutEntry.fromCsvString(line);
                if (workout != null) {
                    workouts.add(workout);
                }
            }
            System.out.println("Loaded " + workouts.size() + " workout entries from " + workoutFilePath);
        } catch (IOException e) {
            System.err.println("Error reading workout file: " + e.getMessage());
        }
    }

    public boolean addUser(UserProfile user) {
        if (users.containsKey(user.getUserId())) {
            System.out.println("User ID '" + user.getUserId() + "' already exists. Please choose a different ID.");
            return false;
        }
        users.put(user.getUserId(), user);
        appendUserToFile(user); // Append new user to file
        System.out.println("User '" + user.getUserId() + "' added successfully.");
        return true;
    }

    private void appendUserToFile(UserProfile user) {
        try (FileWriter fw = new FileWriter(userFilePath, true); // 'true' for append mode
             PrintWriter pw = new PrintWriter(new BufferedWriter(fw))) {
            pw.println(user.toCsvString());
        } catch (IOException e) {
            System.err.println("Error saving new user to file: " + e.getMessage());
        }
    }

    // Updates an existing user's details by rewriting the entire users.csv file
    public void updateUserInFile(UserProfile updatedUser) {
        // Update in memory first
        users.put(updatedUser.getUserId(), updatedUser); 

        // Rewrite the entire file (simpler for small files)
        try (FileWriter fw = new FileWriter(userFilePath, false); // 'false' for overwrite mode
             PrintWriter pw = new PrintWriter(new BufferedWriter(fw))) {
            for (UserProfile user : users.values()) {
                pw.println(user.toCsvString());
            }
        } catch (IOException e) {
            System.err.println("Error updating user in file: " + e.getMessage());
        }
    }


    public UserProfile getUser(String userId) {
        return users.get(userId);
    }

    public void displayAllUsers() {
        if (users.isEmpty()) {
            System.out.println("No user profiles found.");
            return;
        }
        System.out.println("\n--- All User Profiles ---");
        System.out.printf("%-15s %-10s %-5s %-10s %-10s\n", "User ID", "Gender", "Age", "Height(cm)", "Weight(kg)");
        System.out.println("-------------------------------------------------------");
        for (UserProfile user : users.values()) {
            System.out.printf("%-15s %-10s %-5d %-10.2f %-10.2f\n", 
                              user.getUserId(), user.getGender(), user.getAge(), 
                              user.getHeightCm(), user.getWeightKg());
        }
        System.out.println("-------------------------------------------------------");
    }

    public void logWorkout(String userId, LocalDate date, String activityType, int durationMinutes, double caloriesBurned) {
        WorkoutEntry newWorkout = new WorkoutEntry(userId, date, activityType, durationMinutes, caloriesBurned);
        workouts.add(newWorkout);
        try (FileWriter fw = new FileWriter(workoutFilePath, true); // Append mode
             PrintWriter pw = new PrintWriter(new BufferedWriter(fw))) {
            pw.println(newWorkout.toCsvString());
        } catch (IOException e) {
            System.err.println("Error logging workout to file: " + e.getMessage());
        }
    }

    public void displayUserWorkouts(String userId) {
        System.out.println("\n--- Workout History for User: " + userId + " ---");
        boolean found = false;
        System.out.printf("%-12s %-25s %-10s %-12s\n", "Date", "Activity", "Duration", "Calories");
        System.out.println("------------------------------------------------------------------");
        for (WorkoutEntry entry : workouts) {
            if (entry.getUserId().equals(userId)) {
                System.out.printf("%-12s %-25s %-10d %-12.2f\n", 
                                  entry.getDate().toString(), 
                                  entry.getActivityType(), 
                                  entry.getDurationMinutes(), 
                                  entry.getCaloriesBurned());
                found = true;
            }
        }
        if (!found) {
            System.out.println("No workout history found for this user.");
        }
        System.out.println("------------------------------------------------------------------");
    }
}

// Helper class for making calorie predictions and daily needs calculations
class CaloriePredictor {

    public CaloriePredictor() {
        // Constructor for initialization
    }

    // --- Workout Calorie Prediction ---
    public double predictWorkoutCalories(String gender, int age, double weightKg, double heightCm, int durationMinutes, double heartRateBPM, String activityType) {
        if (weightKg <= 0 || durationMinutes <= 0 || heartRateBPM <= 0 || age <= 0 || heightCm <= 0) {
            System.err.println("Warning: Invalid input for workout calorie prediction. Returning 0.");
            return 0.0;
        }

        double caloriesPerMinute;

        // More accurate formula considering age, gender, weight, and heart rate
        // Source adapted from various online fitness calculators
        if (gender.equalsIgnoreCase("Male")) {
            caloriesPerMinute = ((age * 0.2017) + (weightKg * 0.1988) + (heartRateBPM * 0.6309) - 55.0969) / 4.184;
        } else { // Female
            caloriesPerMinute = ((age * 0.074) + (weightKg * 0.126) + (heartRateBPM * 0.4472) - 20.4022) / 4.184;
        }

        // Ensure calories per minute isn't negative
        if (caloriesPerMinute < 0) {
            caloriesPerMinute = 0;
        }
        
        // You could add MET value adjustments based on activityType here for even more accuracy
        // For example:
        // double metMultiplier = 1.0;
        // if (activityType.equalsIgnoreCase("Running")) metMultiplier = 1.1;
        // caloriesPerMinute *= metMultiplier; // Adjust based on activity

        return caloriesPerMinute * durationMinutes;
    }

    // --- Daily Calorie Needs Calculation ---

    // Mifflin-St Jeor Equation for BMR (Basal Metabolic Rate)
    // This is a widely accepted formula for calories burned at rest.
    public double calculateBMR(String gender, int age, double heightCm, double weightKg) {
        if (weightKg <= 0 || heightCm <= 0 || age <= 0) {
            System.err.println("Warning: Invalid input for BMR calculation. Returning 0.");
            return 0.0;
        }

        if (gender.equalsIgnoreCase("Male")) {
            return (10 * weightKg) + (6.25 * heightCm) - (5 * age) + 5;
        } else { // Female
            return (10 * weightKg) + (6.25 * heightCm) - (5 * age) - 161;
        }
    }

    // Harris-Benedict Equation for TDEE (Total Daily Energy Expenditure) Factor
    // These factors multiply BMR to get total daily calorie needs based on activity.
    public double calculateTDEE(double bmr, int activityLevelChoice) {
        double activityFactor;
        switch (activityLevelChoice) {
            case 1: // Sedentary
                activityFactor = 1.2;
                break;
            case 2: // Lightly active
                activityFactor = 1.375;
                break;
            case 3: // Moderately active
                activityFactor = 1.55;
                break;
            case 4: // Very active
                activityFactor = 1.725;
                break;
            case 5: // Extra active
                activityFactor = 1.9;
                break;
            default:
                System.err.println("Invalid activity level choice. Using sedentary factor.");
                activityFactor = 1.2; // Default to sedentary
        }
        return bmr * activityFactor;
    }
}