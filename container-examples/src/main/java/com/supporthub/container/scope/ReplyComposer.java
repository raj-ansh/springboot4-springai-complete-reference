package com.supporthub.container.scope;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;

/**
 * A singleton that needs a fresh prototype each time. Injecting ReplyDraft directly would
 * give this singleton one draft forever; ObjectProvider asks the container on every call.
 */
@Service
public class ReplyComposer {

    private final ObjectProvider<ReplyDraft> drafts;

    public ReplyComposer(ObjectProvider<ReplyDraft> drafts) {
        this.drafts = drafts;
    }

    public String compose(String customerName, String answer) {
        return drafts.getObject()
                .add("Hello " + customerName + ",")
                .add(answer)
                .add("Kind regards,\nThe SupportHub team")
                .text();
    }
}
