package com.example.greentracecapstone

import android.content.Intent
import android.os.Bundle
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.button.MaterialButton

class AwarenessDetailsActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_awareness_details)

        val backButton = findViewById<ImageButton>(R.id.btnBack)
        val titleText = findViewById<TextView>(R.id.tvTopicTitle)
        val subtitleText = findViewById<TextView>(R.id.tvTopicSubtitle)
        val detailsText = findViewById<TextView>(R.id.tvTopicDetails)
        val keyFactsText = findViewById<TextView>(R.id.tvKeyFacts)
        val keyFactsDetailsText = findViewById<TextView>(R.id.tvKeyFactsDetails)
        val callToActionText = findViewById<TextView>(R.id.tvCallToAction)
        val callToActionDetailsText = findViewById<TextView>(R.id.tvCallToActionDetails)
        val topicImage = findViewById<ImageView>(R.id.ivTopicImage)
        val additionalImage = findViewById<ImageView>(R.id.ivAdditionalImage)
        val becomeVolunteerButton = findViewById<MaterialButton>(R.id.btnBecomeVolunteer)

        backButton.setOnClickListener { finish() }

        val title = intent.getStringExtra(EXTRA_TITLE).orEmpty()

        titleText.text = title
        subtitleText.text = getTopicSubtitle(title)
        detailsText.text = getTopicDetails(title)
        keyFactsText.text = getTopicKeyFactsTitle(title)
        keyFactsDetailsText.text = getTopicKeyFactsDetails(title)
        callToActionText.text = getTopicCallToActionTitle(title)
        callToActionDetailsText.text = getTopicCallToActionDetails(title)

        // Set topic-specific images
        topicImage.setImageResource(getTopicImageResource(title))
        additionalImage.setImageResource(getAdditionalImageResource(title))

        becomeVolunteerButton.setOnClickListener {
            startActivity(Intent(this, ActivitiesActivity::class.java))
        }
    }

    private fun getTopicImageResource(title: String): Int {
        return when (title) {
            getString(R.string.card_title_forest_guardians) -> R.drawable.learn_img_1
            getString(R.string.card_title_reforestation) -> R.drawable.learn_img_2
            getString(R.string.card_title_report_fast) -> R.drawable.learn_img_3
            getString(R.string.card_title_community) -> R.drawable.learn_img_4
            getString(R.string.card_title_tree_species) -> R.drawable.narra02
            else -> R.drawable.ic_profile_placeholder
        }
    }

    private fun getAdditionalImageResource(title: String): Int {
        return when (title) {
            getString(R.string.card_title_forest_guardians) -> R.drawable.learn_img_1_secondary
            getString(R.string.card_title_reforestation) -> R.drawable.learn_img_2_secondary
            getString(R.string.card_title_report_fast) -> R.drawable.learn_img_3_secondary
            getString(R.string.card_title_community) -> R.drawable.learn_img_4_secondary
            getString(R.string.card_title_tree_species) -> R.drawable.mahogany02
            else -> R.drawable.ic_profile_placeholder
        }
    }

    private fun getTopicSubtitle(title: String): String {
        return when (title) {
            getString(R.string.card_title_forest_guardians) -> getString(R.string.awareness_subtitle_forest_guardians)
            getString(R.string.card_title_reforestation) -> getString(R.string.awareness_subtitle_reforestation)
            getString(R.string.card_title_report_fast) -> getString(R.string.awareness_subtitle_report_fast)
            getString(R.string.card_title_community) -> getString(R.string.awareness_subtitle_community)
            getString(R.string.card_title_tree_species) -> getString(R.string.awareness_subtitle_tree_species)
            else -> ""
        }
    }

    private fun getTopicDetails(title: String): String {
        return when (title) {
            getString(R.string.card_title_forest_guardians) -> getString(R.string.awareness_detail_forest_guardians)
            getString(R.string.card_title_reforestation) -> getString(R.string.awareness_detail_reforestation)
            getString(R.string.card_title_report_fast) -> getString(R.string.awareness_detail_report_fast)
            getString(R.string.card_title_community) -> getString(R.string.awareness_detail_community)
            getString(R.string.card_title_tree_species) -> getString(R.string.awareness_detail_tree_species)
            else -> ""
        }
    }

    private fun getTopicKeyFactsTitle(title: String): String {
        return when (title) {
            getString(R.string.card_title_forest_guardians) -> getString(R.string.awareness_key_facts_forest_guardians)
            getString(R.string.card_title_reforestation) -> getString(R.string.awareness_key_facts_reforestation)
            getString(R.string.card_title_report_fast) -> getString(R.string.awareness_key_facts_report_fast)
            getString(R.string.card_title_community) -> getString(R.string.awareness_key_facts_community)
            getString(R.string.card_title_tree_species) -> getString(R.string.awareness_key_facts_tree_species)
            else -> ""
        }
    }

    private fun getTopicKeyFactsDetails(title: String): String {
        return when (title) {
            getString(R.string.card_title_forest_guardians) -> getString(R.string.awareness_key_facts_details_forest_guardians)
            getString(R.string.card_title_reforestation) -> getString(R.string.awareness_key_facts_details_reforestation)
            getString(R.string.card_title_report_fast) -> getString(R.string.awareness_key_facts_details_report_fast)
            getString(R.string.card_title_community) -> getString(R.string.awareness_key_facts_details_community)
            getString(R.string.card_title_tree_species) -> getString(R.string.awareness_key_facts_details_tree_species)
            else -> ""
        }
    }

    private fun getTopicCallToActionTitle(title: String): String {
        return when (title) {
            getString(R.string.card_title_forest_guardians) -> getString(R.string.awareness_call_to_action_forest_guardians)
            getString(R.string.card_title_reforestation) -> getString(R.string.awareness_call_to_action_reforestation)
            getString(R.string.card_title_report_fast) -> getString(R.string.awareness_call_to_action_report_fast)
            getString(R.string.card_title_community) -> getString(R.string.awareness_call_to_action_community)
            getString(R.string.card_title_tree_species) -> getString(R.string.awareness_call_to_action_tree_species)
            else -> ""
        }
    }

    private fun getTopicCallToActionDetails(title: String): String {
        return when (title) {
            getString(R.string.card_title_forest_guardians) -> getString(R.string.awareness_call_to_action_details_forest_guardians)
            getString(R.string.card_title_reforestation) -> getString(R.string.awareness_call_to_action_details_reforestation)
            getString(R.string.card_title_report_fast) -> getString(R.string.awareness_call_to_action_details_report_fast)
            getString(R.string.card_title_community) -> getString(R.string.awareness_call_to_action_details_community)
            getString(R.string.card_title_tree_species) -> getString(R.string.awareness_call_to_action_details_tree_species)
            else -> ""
        }
    }

    companion object {
        const val EXTRA_TITLE = "extra_title"
        const val EXTRA_DETAILS = "extra_details"
    }
}
