package com.example.ui.i18n

import com.example.model.AppLanguage

data class LocalizedCopy(
    val navHome: String,
    val navAnalysis: String,
    val navBoq: String,
    val navProjects: String,
    val navMore: String,
    val greeting: String,
    val greetingSubtitle: String,
    val newEstimate: String,
    val howItWorks: String,
    val totalProjects: String,
    val estValue: String,
    val avgCostPerSqFt: String,
    val recentProjects: String,
    val costBreakdown: String,
    val viewAll: String,
    val blueprintAnalyzer: String,
    val boqAndMaterials: String,
    val costCalculator: String,
    val quotations: String,
    val aiExpert: String,
    val settings: String,
    val projectReport: String
)

object AppStrings {
    private val english = LocalizedCopy(
        navHome = "Home",
        navAnalysis = "Analysis",
        navBoq = "BOQ",
        navProjects = "Projects",
        navMore = "More",
        greeting = "Hello, Builder!",
        greetingSubtitle = "Let's plan your dream project today",
        newEstimate = "New Estimate",
        howItWorks = "How It Works",
        totalProjects = "Total Projects",
        estValue = "Est. Value",
        avgCostPerSqFt = "Avg Cost / Sq Ft",
        recentProjects = "Recent Projects",
        costBreakdown = "Cost Breakdown",
        viewAll = "View All",
        blueprintAnalyzer = "Blueprint Analyzer",
        boqAndMaterials = "BOQ & Materials",
        costCalculator = "Cost Calculator",
        quotations = "Quotations",
        aiExpert = "AI Construction Expert",
        settings = "Settings",
        projectReport = "Project Report"
    )

    private val kannada = LocalizedCopy(
        navHome = "ಮುಖಪುಟ",
        navAnalysis = "ವಿಶ್ಲೇಷಣೆ",
        navBoq = "BOQ ಪಟ್ಟಿ",
        navProjects = "ಯೋಜನೆಗಳು",
        navMore = "ಇನ್ನಷ್ಟು",
        greeting = "ನಮಸ್ಕಾರ, ಬಿಲ್ಡರ್!",
        greetingSubtitle = "ನಿಮ್ಮ ಕನಸಿನ ಮನೆ ವೆಚ್ಚವನ್ನು ಇಂದೇ ಯೋಜಿಸಿ",
        newEstimate = "ಹೊಸ ಅಂದಾಜು",
        howItWorks = "ಹೇಗೆ ಕೆಲಸ ಮಾಡುತ್ತದೆ",
        totalProjects = "ಒಟ್ಟು ಯೋಜನೆಗಳು",
        estValue = "ಅಂದಾಜು ಮೌಲ್ಯ",
        avgCostPerSqFt = "ಸರಾಸರಿ ದರ / ಚ.ಅಡಿ",
        recentProjects = "ಇತ್ತೀಚಿನ ಯೋಜನೆಗಳು",
        costBreakdown = "ವೆಚ್ಚ ವಿಭಜನೆ",
        viewAll = "ಎಲ್ಲಾ ನೋಡಿ",
        blueprintAnalyzer = "ಬ್ಲೂಪ್ರಿಂಟ್ ವಿಶ್ಲೇಷಕ",
        boqAndMaterials = "BOQ ಮತ್ತು ಸಾಮಗ್ರಿ ದರ",
        costCalculator = "ವೆಚ್ಚ ಕ್ಯಾಲ್ಕುಲೇಟರ್",
        quotations = "ಕೊಟೇಶನ್ ಹೋಲಿಕೆ",
        aiExpert = "AI ನಿರ್ಮಾಣ ತಜ್ಞ",
        settings = "ಸೆಟ್ಟಿಂಗ್‌ಗಳು",
        projectReport = "ಯೋಜನೆ ವರದಿ (PDF)"
    )

    fun forLanguage(language: AppLanguage): LocalizedCopy =
        if (language == AppLanguage.KANNADA) kannada else english
}
