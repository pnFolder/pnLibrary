package org.pnfolder.pnlibrary.core.events;

import org.pnfolder.pnlibrary.api.events.ResultedEvent;

final class SyncCheck extends ResultedEvent<ResultedEvent.GenericResult> {
    private ResultedEvent.GenericResult result = ResultedEvent.GenericResult.allowed();

    @Override
    public ResultedEvent.GenericResult getResult() {
        return result;
    }

    @Override
    public void setResult(ResultedEvent.GenericResult value) {
        result = value;
    }
}
