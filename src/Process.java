import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;

import org.jfree.chart.ChartFactory;
import org.jfree.chart.ChartPanel;
import org.jfree.chart.JFreeChart;
import org.jfree.chart.labels.StandardCategoryItemLabelGenerator;
import org.jfree.chart.plot.CategoryPlot;
import org.jfree.chart.plot.PlotOrientation;
import org.jfree.chart.plot.ValueMarker;
import org.jfree.chart.plot.XYPlot;
import org.jfree.chart.renderer.category.BarRenderer;
import org.jfree.chart.renderer.category.StandardBarPainter;
import org.jfree.chart.renderer.xy.XYLineAndShapeRenderer;
import org.jfree.chart.ui.RectangleAnchor;
import org.jfree.chart.ui.TextAnchor;
import org.jfree.data.category.DefaultCategoryDataset;
import org.jfree.data.xy.XYSeries;
import org.jfree.data.xy.XYSeriesCollection;


import java.io.IOException;
import java.text.DecimalFormat;
import java.util.Scanner;
import java.util.concurrent.atomic.AtomicIntegerArray;
import java.util.concurrent.atomic.DoubleAdder;

public class Process {

    Histogramma histogramma;
    Scanner read;
    DecimalFormat df = new DecimalFormat("#.##");

    public void drawHistograms() {
        histogramma = new Histogramma();
        read = new Scanner(System.in);
        ImageLoader imageLoader = new ImageLoader();
        BufferedImage img;

        int n;
        int nThreads = Runtime.getRuntime().availableProcessors();;
        System.out.println("A beolvasandó kép (1-4):");
        System.out.println("CPU magok száma: " + nThreads);

        try{
            n = read.nextInt();
            img = imageLoader.loadedImages().get(n);
        } catch (IndexOutOfBoundsException e) {
            n = 3;
            img = imageLoader.loadedImages().get(n);
        }

        int total = img.getWidth()*img.getHeight();
        System.out.println(n + ".kép beolvasása:");
        System.out.println("Pixelek száma: " + img.getWidth()*img.getHeight());
        displayImage(img);

        System.out.println("-------------------------");
        System.out.println("Single-threaded histogram");
        System.out.println("Fényerősségek gyakorisága:");
        int i0 = 50; int di = 50;

        float[] singleValues =new float[255];

        double startTime = System.nanoTime();
        for (int i = i0; i < 255; i++) {
            singleValues[i] = histogramma.histSingleBrightness(img, i);
        }
        double endTime = System.nanoTime();
        System.out.println("Képfeldolgozási idő: " + (endTime - startTime) / 1_000_000_000.0 + "s");


        for (int i = i0; i < 255; i=i+di) {
            System.out.println(i + " : " +
                    df.format(100 * singleValues[i]/(img.getWidth()*img.getHeight())) + "%");
        }

        pause();
        System.out.println("-------------------------");
        System.out.println("Multi-thread histogram with 1 atomic vec4 array (RGBA)");
        System.out.println("Színcsatornák intenzitás-gyakoriságának diagrammjai");

        XYSeriesCollection dataset;
        JFreeChart chart;
        XYLineAndShapeRenderer rend;
        JFrame frame;

        startTime = System.nanoTime();
        AtomicIntegerArray[] values = histogramma.histmultiThreadVec4ArrayEqualation(img,nThreads);
        endTime = System.nanoTime();
        System.out.println("Képfeldolgozási idő: " + (endTime - startTime) / 1_000_000_000.0 + "s");

        XYSeries redLuminancevalues = new XYSeries("Red");
        XYSeries greenLuminancevalues = new XYSeries("Green");
        XYSeries blueLuminancevalues = new XYSeries("Blue");

        for (int i = 0; i < 256; i++) {
            double rv = values[0].get(i);
            double gv = values[1].get(i);
            double bv = values[2].get(i);

            redLuminancevalues.add(i, (100*rv)/total);
            greenLuminancevalues.add(i, (100*gv)/total);
            blueLuminancevalues.add(i, (100*bv)/total);
        }

        //Piros színcsatorna fényerősség-gyakorisága:
        dataset = new XYSeriesCollection();
        dataset.addSeries(redLuminancevalues);
        chart = ChartFactory.createHistogram("Red channel intensity-rate",
                "Brightness",
                "Rate (%)",
                dataset,
                PlotOrientation.VERTICAL,
                false, true, false);
        rend = new XYLineAndShapeRenderer(true, true);
        chart.getXYPlot().setBackgroundPaint(Color.WHITE);
        chart.getXYPlot().setDomainGridlinePaint(Color.WHITE);
        chart.getXYPlot().setRangeGridlinePaint(Color.WHITE);
        chart.getXYPlot().getDomainAxis().setRange(0,256);
        chart.getXYPlot().setOutlineVisible(false);
        chart.getXYPlot().getRangeAxis().setAutoRange(true);
        chart.setAntiAlias(true);

        rend.setSeriesPaint(0, Color.RED);
        rend.setSeriesStroke(0, new BasicStroke(2f));
        chart.getXYPlot().setRenderer(rend);

        frame = new JFrame("Red channel intensity-rate");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setContentPane(new ChartPanel(chart));
        frame.pack();
        frame.setVisible(true);

        //Zöld színcsatorna fényerősség-gyakorisága:
        dataset = new XYSeriesCollection();
        dataset.addSeries(greenLuminancevalues);
        chart = ChartFactory.createHistogram("Green channel intensity-rate",
                "Brightness",
                "Rate (%)",
                dataset,
                PlotOrientation.VERTICAL,
                false, true, false);
        rend = new XYLineAndShapeRenderer(true, true);
        chart.getXYPlot().setBackgroundPaint(Color.WHITE);
        chart.getXYPlot().setDomainGridlinePaint(Color.WHITE);
        chart.getXYPlot().setRangeGridlinePaint(Color.WHITE);
        chart.getXYPlot().getDomainAxis().setRange(0,256);
        chart.getXYPlot().setOutlineVisible(false);
        chart.getXYPlot().getRangeAxis().setAutoRange(true);
        chart.setAntiAlias(true);

        rend.setSeriesPaint(0, Color.GREEN);
        rend.setSeriesStroke(0, new BasicStroke(2f));
        chart.getXYPlot().setRenderer(rend);


        frame = new JFrame("Green channel intensity-rate");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setContentPane(new ChartPanel(chart));
        frame.pack();
        frame.setVisible(true);

        //Kék színcsatorna fényerősség-gyakorisága:
        dataset = new XYSeriesCollection();
        dataset.addSeries(blueLuminancevalues);
        chart = ChartFactory.createHistogram("Blue channel intensity-rate",
                "Brightness",
                "Rate (%)",
                dataset,
                PlotOrientation.VERTICAL,
                false, true, false);
        rend = new XYLineAndShapeRenderer(true, true);
        chart.getXYPlot().setBackgroundPaint(Color.WHITE);
        chart.getXYPlot().setDomainGridlinePaint(Color.WHITE);
        chart.getXYPlot().setRangeGridlinePaint(Color.WHITE);
        chart.getXYPlot().getDomainAxis().setRange(0,256);
        chart.getXYPlot().setOutlineVisible(false);
        chart.getXYPlot().getRangeAxis().setAutoRange(true);
        chart.setAntiAlias(true);

        rend.setSeriesPaint(0, Color.BLUE);
        rend.setSeriesStroke(0, new BasicStroke(2f));
        chart.getXYPlot().setRenderer(rend);


        frame = new JFrame("Blue channel intensity-rate");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setContentPane(new ChartPanel(chart));
        frame.pack();
        frame.setVisible(true);

        pause();
        System.out.println("-------------------------");
        System.out.println("Multi-thread histogram with 4 atomic float array (R,G,B,A)");
        System.out.println("LUT-táblák (színdominancia) ábrázolása");

        startTime = System.nanoTime();
        DoubleAdder[][] values2 = histogramma.histmultiThread4FloatArraysLUT(img, nThreads);
        endTime = System.nanoTime();
        System.out.println("Képfeldolgozási idő: " + (endTime - startTime) / 1_000_000_000.0 + "s");

        // Canal-dominants
        int[] rLUT = histogramma.buildDominantColorLUT(values2[0], 8);
        int[] gLUT = histogramma.buildDominantColorLUT(values2[1], 8);
        int[] bLUT = histogramma.buildDominantColorLUT(values2[2], 8);

        // Dataset for portrayal
        XYSeries seriesR = new XYSeries("Red LUT mapping");
        XYSeries seriesG = new XYSeries("Green LUT mapping");
        XYSeries seriesB = new XYSeries("Blue LUT mapping");
        for (int i = 0; i < rLUT.length; i++) {
            seriesR.add(i, rLUT[i]);
            seriesG.add(i, gLUT[i]);
            seriesB.add(i, bLUT[i]);
        }

        XYSeriesCollection dataset2 = new XYSeriesCollection();
        dataset2.addSeries(seriesR); dataset2.addSeries(seriesG); dataset2.addSeries(seriesB);

        chart = ChartFactory.createXYLineChart(
                "Dominant Color LUT",
                "Input intensity (0–255)",
                "Mapped dominant intensity",
                dataset2,
                PlotOrientation.VERTICAL,
                true,
                true,
                false
        );

        // Nice defaults
        chart.setAntiAlias(true);

        // Axis ranges: keep everything in 0..255
        XYPlot plot = chart.getXYPlot();
        plot.getDomainAxis().setRange(0, 255);
        plot.getRangeAxis().setRange(0, 255);

        // Style the three series (lines only, different colors / strokes)
        XYLineAndShapeRenderer r = new XYLineAndShapeRenderer(true, false);
        r.setSeriesPaint(0, Color.RED);
        r.setSeriesPaint(1, Color.GREEN);
        r.setSeriesPaint(2, Color.BLUE);
        r.setSeriesStroke(0, new BasicStroke(2.0f));
        r.setSeriesStroke(1, new BasicStroke(2.0f));
        r.setSeriesStroke(2, new BasicStroke(2.0f));
        plot.setRenderer(r);

        frame = new JFrame("RGBT LUT mapping");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setContentPane(new ChartPanel(chart));
        frame.pack();
        frame.setVisible(true);

        pause();
        System.out.println("-------------------------");
        System.out.println("Multi-thread histogram with 4 atomic float array (R,G,B,A) and summarize");
        System.out.println("Összegzés és átlagos luminancia kiszámítása");

        startTime = System.nanoTime();
        DoubleAdder values3[] = histogramma.histmultiThread4FloatArraysAndSummarize(img,nThreads);
        endTime = System.nanoTime();
        System.out.println("Képfeldolgozási idő: " + (endTime - startTime) / 1_000_000_000.0 + "s");

        double avgR   = values3[0].doubleValue();
        double avgG   = values3[1].doubleValue();
        double avgB   = values3[2].doubleValue();
        double avgY   = values3[3].doubleValue();

        //Diagramm-oszlopok definiálása
        DefaultCategoryDataset bars = new DefaultCategoryDataset();
        bars.addValue(avgR, "Red",   "Red channel");
        bars.addValue(avgG, "Green", "Green channel");
        bars.addValue(avgB, "Blue",  "Blue channel");

        //Diagramm-panel létrehozása
        chart = ChartFactory.createBarChart(
                "Average Channel Luminance",
                "Channel",
                "Luminance (0–255)",
                bars,
                PlotOrientation.VERTICAL,
                false,   // legend off (как ты просил)
                true,
                false
        );

        //Oszlopk létrehozása a diagrammhoz
        CategoryPlot plot2 = (CategoryPlot) chart.getPlot();
        BarRenderer bar = (BarRenderer) plot2.getRenderer();
        bar.setSeriesPaint(0, Color.RED);
        bar.setSeriesPaint(1, new Color(0, 160, 0));
        bar.setSeriesPaint(2, Color.BLUE);
        bar.setBarPainter(new StandardBarPainter());
        bar.setDrawBarOutline(false);

        bar.setDefaultItemLabelsVisible(true);
        bar.setDefaultItemLabelGenerator(new StandardCategoryItemLabelGenerator());

        //Trend-vonal létrehozása
        ValueMarker avgMarker = new ValueMarker(avgY);
        avgMarker.setPaint(Color.DARK_GRAY);
        avgMarker.setStroke(new BasicStroke(2.0f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_BEVEL,
                0, new float[]{6f, 6f}, 0)); // пунктир
        avgMarker.setLabel("Luminance = " + String.format("%.2f", avgY));
        avgMarker.setLabelPaint(Color.DARK_GRAY);
        avgMarker.setLabelAnchor(RectangleAnchor.TOP_LEFT);
        avgMarker.setLabelTextAnchor(TextAnchor.BOTTOM_LEFT);
        plot2.addRangeMarker(avgMarker);

        frame = new JFrame("Avarage luminance");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setContentPane(new ChartPanel(chart));
        frame.pack();
        frame.setVisible(true);


    }

    private void pause(){
        System.out.println("\nPress ENTER to continue...");
        try {
            System.in.read();
            read.nextLine();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private void displayImage(BufferedImage img) {
        JFrame frame = new JFrame();
        JPanel panel = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                g.drawImage(img, 0, 0, null);
            }
        };

        panel.setLayout(null);
        panel.setPreferredSize(new Dimension(img.getWidth(), img.getHeight()));

        frame.setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        frame.setSize(img.getWidth(), img.getHeight());
        frame.setLocationRelativeTo(null);
        frame.getContentPane().add(panel, BorderLayout.CENTER);
        frame.pack();
        frame.setVisible(true);
    }

}
