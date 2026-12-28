package org.emoncms.myapps;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.view.animation.AnimationUtils;
import android.widget.TextView;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.appcompat.app.ActionBar;
import androidx.appcompat.app.ActionBarDrawerToggle;
import androidx.appcompat.widget.Toolbar;
import androidx.core.graphics.Insets;
import androidx.core.view.GravityCompat;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import androidx.drawerlayout.widget.DrawerLayout;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.fragment.app.FragmentStatePagerAdapter;
import androidx.preference.PreferenceManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.viewpager.widget.ViewPager;

import org.emoncms.myapps.myelectric.MyElectricSettings;
import org.emoncms.myapps.settings.AccountSettingsActivity;
import org.emoncms.myapps.settings.SettingsActivity;
import org.emoncms.myapps.widget.CirclePageIndicator;

/**
 * Handles navigation, account changing and pager
 */
public class MainActivity extends BaseActivity implements AccountListChangeListener {
    private Toolbar mToolbar;
    private DrawerLayout mDrawer;

    private TextView accountSelector;
    private RecyclerView navAccountView;
    private RecyclerView navPageView;
    private MyPagerAdapter pagerAdapter;
    private ViewPager vpPager;

    private boolean fullScreenRequested;
    private boolean systemBarsCurrentlyVisible = true;

    private boolean accountListVisible = false;

    private final Handler mFullscreenHandler = new Handler(Looper.getMainLooper());
    private OnBackPressedCallback drawerBackCallback;

    public static class MyPagerAdapter extends FragmentStatePagerAdapter implements PageChangeListener {

        public MyPagerAdapter(FragmentManager fragmentManager) {
            super(fragmentManager, BEHAVIOR_RESUME_ONLY_CURRENT_FRAGMENT);
            EmonApplication.get().addPageChangeListener(this);
        }

        @Override
        public int getCount() {
            return EmonApplication.get().getPages().size();
        }

        // Returns the fragment to display for that page
        @NonNull
        @Override
        public Fragment getItem(int position) {
            Log.d("emon", "making page " + position);
            return MyElectricMainFragment.newInstance(EmonApplication.get().getPages().get(position));
        }

        @Override
        public int getItemPosition(@NonNull Object object) {
            // Will cause all cached fragments to be recreated. No problem.
            return POSITION_NONE;
        }

        // Returns the page title for the top indicator
        @Override
        public CharSequence getPageTitle(int position) {
            return EmonApplication.get().getPages().get(position).getName();
        }

        @Override
        public void onAddPage(MyElectricSettings settings) {
            notifyDataSetChanged();
        }

        @Override
        public void onDeletePage(MyElectricSettings settings) {
            notifyDataSetChanged();
        }

        @Override
        public void onUpdatePage(MyElectricSettings settings) {
            notifyDataSetChanged();
        }

        @Override
        public void finishUpdate(@NonNull ViewGroup container) {
            try {
                super.finishUpdate(container);
            } catch (NullPointerException nullPointerException) {
                Log.w("emon-main", "Caught NullPointerException in FragmentStatePagerAdapter.finishUpdate", nullPointerException);
            }
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        UpgradeManager.doUpgrade(this);

        PreferenceManager.setDefaultValues(this, R.xml.main_preferences, false);
        PreferenceManager.setDefaultValues(this, R.xml.me_preferences, false);

        SharedPreferences sp = PreferenceManager.getDefaultSharedPreferences(getBaseContext());
        setKeepScreenOn(sp.getBoolean(getString(R.string.setting_keepscreenon), false));

        setContentView(R.layout.activity_main);

        mToolbar = findViewById(R.id.main_toolbar);
        setSupportActionBar(mToolbar);

        setUpNavigation();
        setUpInsetsAndFullscreen();
        setUpBackNavigation();

        EmonApplication.get().addAccountChangeListener(this);
    }

    private void setUpInsetsAndFullscreen() {
        View mainContent = findViewById(R.id.main_content);
        final int toolbarPadLeft = mToolbar.getPaddingLeft();
        final int toolbarPadTop = mToolbar.getPaddingTop();
        final int toolbarPadRight = mToolbar.getPaddingRight();
        final int toolbarPadBottom = mToolbar.getPaddingBottom();

        ViewCompat.setOnApplyWindowInsetsListener(mainContent, (v, windowInsets) -> {
            Insets bars = windowInsets.getInsets(
                    WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout());
            mToolbar.setPadding(
                    toolbarPadLeft + bars.left,
                    toolbarPadTop + bars.top,
                    toolbarPadRight + bars.right,
                    toolbarPadBottom);
            v.setPadding(0, 0, 0, bars.bottom);

            boolean statusBarsVisible = windowInsets.isVisible(WindowInsetsCompat.Type.statusBars());
            if (statusBarsVisible != systemBarsCurrentlyVisible) {
                systemBarsCurrentlyVisible = statusBarsVisible;
                onSystemBarsVisibilityChanged(statusBarsVisible);
            }
            return windowInsets;
        });
        ViewCompat.requestApplyInsets(mainContent);

        View drawerContainer = findViewById(R.id.drawer);
        if (drawerContainer != null) {
            ViewCompat.setOnApplyWindowInsetsListener(drawerContainer, (v, windowInsets) -> {
                Insets bars = windowInsets.getInsets(
                        WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout());
                v.setPadding(bars.left, bars.top, 0, bars.bottom);
                return windowInsets;
            });
        }
    }

    private void setUpBackNavigation() {
        drawerBackCallback = new OnBackPressedCallback(false) {
            @Override
            public void handleOnBackPressed() {
                if (mDrawer != null && mDrawer.isDrawerOpen(GravityCompat.START)) {
                    mDrawer.closeDrawer(GravityCompat.START);
                }
            }
        };
        getOnBackPressedDispatcher().addCallback(this, drawerBackCallback);

        mDrawer.addDrawerListener(new DrawerLayout.SimpleDrawerListener() {
            @Override
            public void onDrawerOpened(@NonNull View drawerView) {
                drawerBackCallback.setEnabled(true);
            }

            @Override
            public void onDrawerClosed(@NonNull View drawerView) {
                drawerBackCallback.setEnabled(false);
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        SharedPreferences sp = PreferenceManager.getDefaultSharedPreferences(getBaseContext());
        setKeepScreenOn(sp.getBoolean(getString(R.string.setting_keepscreenon), false));

        if (EmonApplication.get().getAccounts().isEmpty()) {
            openSettingsActivity();
        }

        // We could have just got back from PageSettings, so set page title if it changed
        ActionBar actionBar = getSupportActionBar();
        if (actionBar != null && !EmonApplication.get().getPages().isEmpty() && vpPager != null) {
            int currentItem = vpPager.getCurrentItem();
            if (currentItem >= 0 && currentItem < EmonApplication.get().getPages().size()) {
                Log.d("emon-main", "Resumed setting title to " + EmonApplication.get().getPages().get(currentItem).getName());
            }
            actionBar.setTitle(EmonApplication.get().getAccounts().get(EmonApplication.get().getCurrentAccount()));
        }

        // We could have just got back from adding first account.
        if (!EmonApplication.get().getAccounts().isEmpty() && EmonApplication.get().getPages().isEmpty()) {
            accountSelector.setText(EmonApplication.get().getAccounts().get(EmonApplication.get().getCurrentAccount()));
            EmonApplication.get().addFirstPage();
        }
    }

    @Override
    protected void onDestroy() {
        mFullscreenHandler.removeCallbacksAndMessages(null);
        super.onDestroy();
    }

    /**
     * Switch drawer layout contents between accounts and apps
     */
    private void toggleNavigation() {
        if (accountListVisible) {
            navAccountView.setVisibility(View.GONE);
            navPageView.setVisibility(View.VISIBLE);
            accountSelector.setCompoundDrawablesWithIntrinsicBounds(0, 0, R.drawable.ic_arrow_drop_down_black_24dp, 0);
            accountListVisible = false;
        } else {
            navAccountView.setVisibility(View.VISIBLE);
            navPageView.setVisibility(View.GONE);
            accountSelector.setCompoundDrawablesWithIntrinsicBounds(0, 0, R.drawable.ic_arrow_drop_up_black_24dp, 0);
            accountListVisible = true;
        }
    }

    private void setUpNavigation() {
        accountSelector = findViewById(R.id.selectAccount);

        accountSelector.setOnClickListener(view -> toggleNavigation());
        accountSelector.setText(EmonApplication.get().getAccounts().get(EmonApplication.get().getCurrentAccount()));

        // Account list
        navAccountView = findViewById(R.id.accountMenu);
        navAccountView.setVisibility(View.GONE);

        if (navAccountView != null) {
            navAccountView.setHasFixedSize(true);
        }

        OnNavigationClick onAccountClickListener = id -> {
            mDrawer.closeDrawers();
            if ("new".equals(id)) {
                addNewAccount();
            } else {
                toggleNavigation();
                Log.d("main", "Account " + id);
                setCurrentAccount(id);
                ActionBar actionBar = getSupportActionBar();
                if (actionBar != null) {
                    actionBar.setTitle(EmonApplication.get().getAccounts().get(id));
                }
            }
        };

        MenuAccountAdapter accountAdapter = new MenuAccountAdapter(this, onAccountClickListener);
        navAccountView.setAdapter(accountAdapter);
        EmonApplication.get().addAccountChangeListener(accountAdapter);
        navAccountView.setLayoutManager(new LinearLayoutManager(this));

        // Page list
        navPageView = findViewById(R.id.appMenu);
        navPageView.setVisibility(View.VISIBLE);

        if (navPageView != null) {
            navPageView.setHasFixedSize(true);
        }

        setUpPages();

        navPageView.setLayoutManager(new LinearLayoutManager(this));

        // Drawer toggle
        mDrawer = findViewById(R.id.drawer_layout);
        ActionBarDrawerToggle mDrawerToggle = new ActionBarDrawerToggle(this, mDrawer, mToolbar, R.string.open, R.string.close);
        mDrawer.addDrawerListener(mDrawerToggle);
        mDrawerToggle.syncState();
    }

    private void addNewAccount() {
        String newAccountId = EmonApplication.get().addAccount();
        Log.d("emon-main", "Opening New account " + newAccountId);

        Intent intent = new Intent(this, AccountSettingsActivity.class);
        intent.putExtra("account", newAccountId);
        startActivity(intent);
    }

    private void setUpPages() {
        OnNavigationClick onPageClickListener = id -> {
            mDrawer.closeDrawers();
            if ("new".equals(id)) {
                openNewPageSettings();
            } else if ("settings".equals(id)) {
                openSettingsActivity();
            } else {
                vpPager.setCurrentItem(Integer.parseInt(id), true);
            }
        };

        MenuPageAdaptor appAdapter = new MenuPageAdaptor(this, onPageClickListener);
        navPageView.setAdapter(appAdapter);

        vpPager = findViewById(R.id.vpPager);

        if (pagerAdapter != null) {
            // This will wipe the fragments already associated with the pager
            vpPager.setAdapter(null);
            EmonApplication.get().removePageChangeListener(pagerAdapter);
        }

        pagerAdapter = new MyPagerAdapter(getSupportFragmentManager());

        // When swiping between different sections, select the corresponding tab
        vpPager.addOnPageChangeListener(new ViewPager.SimpleOnPageChangeListener() {
            @Override
            public void onPageSelected(int position) {
                if (position >= 0 && position < EmonApplication.get().getPages().size()) {
                    Log.d("emon-main", "Page Changed to " + EmonApplication.get().getPages().get(position).getId());
                    ActionBar actionBar = getSupportActionBar();
                    if (actionBar != null) {
                        EmonApplication.get().currentPageIndex = position;
                    }
                }
            }
        });

        pagerAdapter.notifyDataSetChanged();
        vpPager.setAdapter(pagerAdapter);

        CirclePageIndicator indicator = findViewById(R.id.indicator);
        indicator.setViewPager(vpPager);
    }

    private void setFullScreenIcon(MenuItem item, boolean fullScreen) {
        if (item != null) {
            if (fullScreen) {
                item.setIcon(R.drawable.ic_fullscreen_exit_white_24dp);
            } else {
                item.setIcon(R.drawable.ic_fullscreen_white_24dp);
            }
        }
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        int id = item.getItemId();

        if (id == R.id.action_settings) {
            openPageSettings();
            return true;
        } else if (id == R.id.full_screen) {
            boolean fullScreen = setFullScreen();
            setFullScreenIcon(item, fullScreen);
            return true;
        }

        return super.onOptionsItemSelected(item);
    }

    @Override
    public boolean onPrepareOptionsMenu(Menu menu) {
        super.onPrepareOptionsMenu(menu);
        setFullScreenIcon(menu.findItem(R.id.full_screen), fullScreenRequested);
        return true;
    }

    private void openPageSettings() {
        if (EmonApplication.get().getPages().isEmpty()) {
            openNewPageSettings();
            return;
        }
        Intent intent = new Intent(this, MyElectricSettingsActivity.class);
        int index = vpPager.getCurrentItem();
        if (index >= 0 && index < EmonApplication.get().getPages().size()) {
            MyElectricSettings settings = EmonApplication.get().getPages().get(index);
            intent.putExtra("settings", settings);
        }
        startActivity(intent);
    }

    private void openNewPageSettings() {
        Intent intent = new Intent(this, MyElectricSettingsActivity.class);
        startActivity(intent);
    }

    private void setCurrentAccount(String accountId) {
        EmonApplication.get().setCurrentAccount(accountId);
        accountSelector.setText(EmonApplication.get().getAccounts().get(EmonApplication.get().getCurrentAccount()));
        setUpPages();
    }

    public boolean setFullScreen() {
        if (fullScreenRequested) {
            mFullscreenHandler.removeCallbacksAndMessages(null);
            WindowInsetsControllerCompat controller =
                    WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView());
            controller.show(WindowInsetsCompat.Type.systemBars());
            ActionBar ab = getSupportActionBar();
            if (ab != null && !ab.isShowing()) {
                mToolbar.startAnimation(AnimationUtils.loadAnimation(this, R.anim.slide_down));
                ab.show();
            }
        } else {
            mFullscreenHandler.post(mSetFullScreenRunner);
        }

        fullScreenRequested = !fullScreenRequested;
        return fullScreenRequested;
    }

    private final Runnable mSetFullScreenRunner = new Runnable() {
        @Override
        public void run() {
            WindowInsetsControllerCompat controller =
                    WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView());
            controller.setSystemBarsBehavior(
                    WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
            controller.hide(WindowInsetsCompat.Type.systemBars());
        }
    };

    public void setKeepScreenOn(boolean keepScreenOn) {
        if (keepScreenOn) {
            getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        } else {
            getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        }
    }

    private void onSystemBarsVisibilityChanged(boolean barsVisible) {
        ActionBar ab = getSupportActionBar();
        if (ab == null) {
            return;
        }

        if (barsVisible || !fullScreenRequested) {
            if (!ab.isShowing()) {
                mToolbar.startAnimation(AnimationUtils.loadAnimation(MainActivity.this, R.anim.slide_down));
                ab.show();
            }
            if (fullScreenRequested && barsVisible) {
                mFullscreenHandler.removeCallbacks(mSetFullScreenRunner);
                mFullscreenHandler.postDelayed(mSetFullScreenRunner, 5000);
            }
        } else {
            if (ab.isShowing()) {
                mToolbar.startAnimation(AnimationUtils.loadAnimation(MainActivity.this, R.anim.slide_up));
                ab.hide();
            }
        }
    }

    private void openSettingsActivity() {
        Intent intent = new Intent(this, SettingsActivity.class);
        startActivity(intent);
    }

    @Override
    public void onAddAccount(String id, String name) {
        if (id.equals(EmonApplication.get().getCurrentAccount())) {
            accountSelector.setText(EmonApplication.get().getAccounts().get(EmonApplication.get().getCurrentAccount()));
        }
    }

    @Override
    public void onDeleteAccount(String id) {
    }

    @Override
    public void onUpdateAccount(String id, String name) {
        if (id.equals(EmonApplication.get().getCurrentAccount())) {
            accountSelector.setText(EmonApplication.get().getAccounts().get(EmonApplication.get().getCurrentAccount()));
        }
    }
}