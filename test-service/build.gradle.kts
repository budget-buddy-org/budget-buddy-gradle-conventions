plugins { id("com.budget.buddy.spring-service") }

providers.gradleProperty("contractsOverride").orNull?.let { version ->
  dependencies {
    implementation("com.budgetbuddy:budget-buddy-contracts:$version")
  }
}
