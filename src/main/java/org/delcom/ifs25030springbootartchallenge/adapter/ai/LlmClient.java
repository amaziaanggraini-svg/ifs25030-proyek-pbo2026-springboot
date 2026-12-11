package org.delcom.ifs25030springbootartchallenge.adapter.ai;

import org.delcom.ifs25030springbootartchallenge.domain.exception.GenerationException;

public interface LlmClient {

    /** Mengirim satu percakapan dan mengembalikan teks jawaban model. */
    String complete(String systemPrompt, String userPrompt, double temperature)
            throws GenerationException;
}
