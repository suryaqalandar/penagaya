package android.print;

import android.os.Bundle;
import android.os.CancellationSignal;
import android.os.ParcelFileDescriptor;

/**
 * Menulis hasil cetak halaman web langsung ke berkas, tanpa layar cetak Android. Isinya sama dengan "Simpan sebagai PDF" karena
 * pencetaknya sama. Harus berada di paket ini: pembuat kedua callback di bawah hanya terbuka untuk paket android.print.
 */
public final class PembuatPdfWeb {
    public interface Hasil { void selesai(boolean berhasil); }

    private PembuatPdfWeb() {}

    public static void tulis(final PrintDocumentAdapter pencetak, PrintAttributes ukuran, final ParcelFileDescriptor tujuan, final CancellationSignal batal, final Hasil hasil) {
        pencetak.onStart();
        pencetak.onLayout(null, ukuran, batal, new PrintDocumentAdapter.LayoutResultCallback() {
            @Override public void onLayoutFinished(PrintDocumentInfo info, boolean changed) {
                pencetak.onWrite(new PageRange[]{PageRange.ALL_PAGES}, tujuan, batal, new PrintDocumentAdapter.WriteResultCallback() {
                    @Override public void onWriteFinished(PageRange[] pages) { tutup(pages != null && pages.length > 0); }
                    @Override public void onWriteFailed(CharSequence error) { tutup(false); }
                    @Override public void onWriteCancelled() { tutup(false); }
                });
            }
            @Override public void onLayoutFailed(CharSequence error) { tutup(false); }
            @Override public void onLayoutCancelled() { tutup(false); }
            private void tutup(boolean berhasil) {
                try { pencetak.onFinish(); } catch (RuntimeException ignored) { }
                hasil.selesai(berhasil);
            }
        }, new Bundle());
    }
}
