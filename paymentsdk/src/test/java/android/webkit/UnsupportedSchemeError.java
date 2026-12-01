package android.webkit;

public class UnsupportedSchemeError extends WebResourceError {
    @Override
    public int getErrorCode() {
        return WebViewClient.ERROR_UNSUPPORTED_SCHEME;
    }

    @Override
    public CharSequence getDescription() {
        return "net::ERR_UNKNOWN_URL_SCHEME";
    }
}
