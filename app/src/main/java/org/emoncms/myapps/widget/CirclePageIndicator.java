package org.emoncms.myapps.widget;

import android.content.Context;
import android.content.res.TypedArray;
import android.database.DataSetObserver;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.viewpager.widget.PagerAdapter;
import androidx.viewpager.widget.ViewPager;

import org.emoncms.myapps.R;

/**
 * Lightweight AndroidX ViewPager circle indicator replacing the legacy ViewPagerIndicator library.
 */
public class CirclePageIndicator extends View implements ViewPager.OnPageChangeListener {

    private final Paint pagePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private float radius;
    private float strokeWidth;

    @Nullable
    private ViewPager viewPager;
    @Nullable
    private PagerAdapter pagerAdapter;
    private int currentPage = 0;
    private float pageOffset = 0f;

    private final DataSetObserver dataSetObserver = new DataSetObserver() {
        @Override
        public void onChanged() {
            requestLayout();
            invalidate();
        }

        @Override
        public void onInvalidated() {
            requestLayout();
            invalidate();
        }
    };

    public CirclePageIndicator(Context context) {
        this(context, null);
    }

    public CirclePageIndicator(Context context, @Nullable AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public CirclePageIndicator(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);

        float density = context.getResources().getDisplayMetrics().density;
        float defaultRadius = 3f * density;
        int defaultPageColor = Color.LTGRAY;
        int defaultFillColor = Color.WHITE;
        int defaultStrokeColor = Color.TRANSPARENT;

        if (attrs != null) {
            TypedArray a = context.obtainStyledAttributes(attrs, R.styleable.CirclePageIndicator, defStyleAttr, 0);
            radius = a.getDimension(R.styleable.CirclePageIndicator_radius, defaultRadius);
            pagePaint.setColor(a.getColor(R.styleable.CirclePageIndicator_pageColor, defaultPageColor));
            fillPaint.setColor(a.getColor(R.styleable.CirclePageIndicator_fillColor, defaultFillColor));
            strokePaint.setColor(a.getColor(R.styleable.CirclePageIndicator_strokeColor, defaultStrokeColor));
            strokeWidth = a.getDimension(R.styleable.CirclePageIndicator_strokeWidth, 0f);
            a.recycle();
        } else {
            radius = defaultRadius;
            pagePaint.setColor(defaultPageColor);
            fillPaint.setColor(defaultFillColor);
            strokePaint.setColor(defaultStrokeColor);
            strokeWidth = 0f;
        }

        pagePaint.setStyle(Paint.Style.FILL);
        fillPaint.setStyle(Paint.Style.FILL);
        strokePaint.setStyle(Paint.Style.STROKE);
        strokePaint.setStrokeWidth(strokeWidth);
    }

    public void setViewPager(@Nullable ViewPager pager) {
        if (this.viewPager != null) {
            this.viewPager.removeOnPageChangeListener(this);
        }
        if (this.pagerAdapter != null) {
            try {
                this.pagerAdapter.unregisterDataSetObserver(dataSetObserver);
            } catch (IllegalStateException ignored) {
                // Already unregistered
            }
        }

        this.viewPager = pager;
        if (pager != null) {
            pager.addOnPageChangeListener(this);
            this.pagerAdapter = pager.getAdapter();
            if (this.pagerAdapter != null) {
                this.pagerAdapter.registerDataSetObserver(dataSetObserver);
            }
            this.currentPage = pager.getCurrentItem();
            this.pageOffset = 0f;
        } else {
            this.pagerAdapter = null;
            this.currentPage = 0;
            this.pageOffset = 0f;
        }
        requestLayout();
        invalidate();
    }

    private int getPageCount() {
        if (viewPager == null || viewPager.getAdapter() == null) {
            return 0;
        }
        return viewPager.getAdapter().getCount();
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int widthMode = MeasureSpec.getMode(widthMeasureSpec);
        int widthSize = MeasureSpec.getSize(widthMeasureSpec);
        int width;
        if (widthMode == MeasureSpec.EXACTLY || viewPager == null) {
            width = widthSize;
        } else {
            int count = getPageCount();
            int desired = (int) (getPaddingLeft() + getPaddingRight()
                    + (count * 2 * radius) + (Math.max(0, count - 1) * radius) + 1);
            width = (widthMode == MeasureSpec.AT_MOST) ? Math.min(desired, widthSize) : desired;
        }

        int heightMode = MeasureSpec.getMode(heightMeasureSpec);
        int heightSize = MeasureSpec.getSize(heightMeasureSpec);
        int height;
        if (heightMode == MeasureSpec.EXACTLY) {
            height = heightSize;
        } else {
            int desired = (int) (2 * radius + getPaddingTop() + getPaddingBottom() + strokeWidth + 1);
            height = (heightMode == MeasureSpec.AT_MOST) ? Math.min(desired, heightSize) : desired;
        }

        setMeasuredDimension(width, height);
    }

    @Override
    protected void onDraw(@NonNull Canvas canvas) {
        super.onDraw(canvas);

        int count = getPageCount();
        if (count == 0) {
            return;
        }
        if (currentPage >= count) {
            currentPage = count - 1;
            pageOffset = 0f;
        }

        float spacing = radius * 3f;
        float totalWidth = (count - 1) * spacing;
        float startX = getPaddingLeft() + (getWidth() - getPaddingLeft() - getPaddingRight() - totalWidth) / 2f;
        float centerY = getPaddingTop() + (getHeight() - getPaddingTop() - getPaddingBottom()) / 2f;

        float pageFillRadius = radius;
        if (strokeWidth > 0) {
            pageFillRadius -= strokeWidth / 2f;
        }

        for (int i = 0; i < count; i++) {
            float cx = startX + (i * spacing);
            if (pagePaint.getAlpha() > 0) {
                canvas.drawCircle(cx, centerY, pageFillRadius, pagePaint);
            }
            if (strokeWidth > 0 && strokePaint.getAlpha() > 0) {
                canvas.drawCircle(cx, centerY, radius, strokePaint);
            }
        }

        float activeCx = startX + ((currentPage + pageOffset) * spacing);
        canvas.drawCircle(activeCx, centerY, radius, fillPaint);
    }

    @Override
    public void onPageScrolled(int position, float positionOffset, int positionOffsetPixels) {
        currentPage = position;
        pageOffset = positionOffset;
        invalidate();
    }

    @Override
    public void onPageSelected(int position) {
        currentPage = position;
        pageOffset = 0f;
        invalidate();
    }

    @Override
    public void onPageScrollStateChanged(int state) {
        // No-op
    }
}
