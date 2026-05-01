package org.chibios.freemarker.codefirst.ide;

import org.eclipse.ui.plugin.AbstractUIPlugin;
import org.osgi.framework.BundleContext;

public class Plugin extends AbstractUIPlugin {

    public static final String PLUGIN_ID = "org.chibios.freemarker.codefirst.ide";

    private static Plugin instance;

    @Override
    public void start(BundleContext context) throws Exception {
        super.start(context);
        instance = this;
    }

    @Override
    public void stop(BundleContext context) throws Exception {
        instance = null;
        super.stop(context);
    }

    public static Plugin getDefault() {
        return instance;
    }
}
