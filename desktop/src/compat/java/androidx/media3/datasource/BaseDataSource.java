package androidx.media3.datasource;

import java.util.ArrayList;
import java.util.List;

public abstract class BaseDataSource implements DataSource {
    private final boolean isNetwork;
    private final List<TransferListener> listeners = new ArrayList<>(1);
    private DataSpec dataSpec;
    protected BaseDataSource(boolean isNetwork) { this.isNetwork = isNetwork; }
    @Override public final void addTransferListener(TransferListener l) { if (!listeners.contains(l)) listeners.add(l); }
    protected final void transferInitializing(DataSpec spec) { for (TransferListener l : listeners) l.onTransferInitializing(this, spec, isNetwork); }
    protected final void transferStarted(DataSpec spec) { dataSpec = spec; for (TransferListener l : listeners) l.onTransferStart(this, spec, isNetwork); }
    protected final void bytesTransferred(int n) { if (dataSpec != null) for (TransferListener l : listeners) l.onBytesTransferred(this, dataSpec, isNetwork, n); }
    protected final void transferEnded() { if (dataSpec != null) for (TransferListener l : listeners) l.onTransferEnd(this, dataSpec, isNetwork); dataSpec = null; }
}
