plugins { id("com.budget.buddy.spring-service") }

providers.gradleProperty("contractsOverride").orNull?.let { version ->
  dependencies {
    implementation("com.budget.buddy:budget-buddy-contracts:$version")
  }
}
