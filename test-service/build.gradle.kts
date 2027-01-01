plugins { id("com.budget.buddy.spring-service") }
repositories { maven(providers.gradleProperty("pluginRepository").get()) }

providers.gradleProperty("contractsOverride").orNull?.let { version ->
  dependencies {
    implementation("com.budget.buddy:budget-buddy-contracts:$version")
  }
}

dependencies {
  integrationTestImplementation("org.springframework.boot:spring-boot-starter-restclient")
}
