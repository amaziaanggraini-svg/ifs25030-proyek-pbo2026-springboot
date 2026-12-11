package org.delcom.ifs25030springbootartchallenge.adapter.ai;

/** Status integrasi AI untuk UI: enabled = endpoint dan key terisi. */
public record AiStatus(boolean enabled, String model) {
}
