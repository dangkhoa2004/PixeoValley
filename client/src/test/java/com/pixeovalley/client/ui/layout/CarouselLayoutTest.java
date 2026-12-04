package com.pixeovalley.client.ui.layout;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class CarouselLayoutTest {

    private static final float EPS = 1e-4f;

    @Test
    void wrapKeepsSmallOffsetsUnchanged() {
        assertEquals(0f, CarouselLayout.wrap(0, 5), EPS);
        assertEquals(1.5f, CarouselLayout.wrap(1.5f, 5), EPS);
        assertEquals(-2.4f, CarouselLayout.wrap(-2.4f, 5), EPS);
    }

    /** Thẻ cuối (d = 3 của 5 thẻ) phải nằm bên trái thẻ đầu, không xa phía phải. */
    @Test
    void wrapFoldsDistantCardsToShortestWay() {
        assertEquals(-2f, CarouselLayout.wrap(3, 5), EPS);
        assertEquals(2f, CarouselLayout.wrap(-3, 5), EPS);
        assertEquals(-1f, CarouselLayout.wrap(4, 5), EPS);
    }

    @Test
    void wrapWithSingleCardIsAlwaysZero() {
        assertEquals(0f, CarouselLayout.wrap(7.3f, 1), EPS);
    }

    @Test
    void scaleShrinksNeighboursToSideScale() {
        assertEquals(1f, CarouselLayout.scale(0), EPS);
        assertEquals(CarouselLayout.SIDE_SCALE, CarouselLayout.scale(1), EPS);
        assertEquals(CarouselLayout.SIDE_SCALE, CarouselLayout.scale(-1), EPS);
        assertEquals(0.875f, CarouselLayout.scale(0.5f), EPS);
    }

    @Test
    void shadeDarkensNeighbours() {
        assertEquals(1f, CarouselLayout.shade(0), EPS);
        assertEquals(CarouselLayout.SIDE_SHADE, CarouselLayout.shade(-1), EPS);
        assertEquals(0.75f, CarouselLayout.shade(0.5f), EPS);
    }

    @Test
    void alphaFadesOutBeyondNeighbours() {
        assertEquals(1f, CarouselLayout.alpha(0), EPS);
        assertEquals(1f, CarouselLayout.alpha(1), EPS);
        assertEquals(0.5f, CarouselLayout.alpha(1.25f), EPS);
        assertEquals(0f, CarouselLayout.alpha(2), EPS);
    }

    /** Khoảng cách tâm: thẻ kề bên không chồng lên thẻ trung tâm, có khe rõ ràng. */
    @Test
    void stepPlacesNeighbourBesideCentreWithGap() {
        float width = 240;
        float gap = 16;
        float step = CarouselLayout.step(width, gap);
        float centreRightEdge = width / 2;
        float neighbourLeftEdge = step - width * CarouselLayout.SIDE_SCALE / 2;
        assertEquals(gap, neighbourLeftEdge - centreRightEdge, EPS);
    }
}
