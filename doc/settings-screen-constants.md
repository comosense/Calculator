# Constants in `SettingsScreen.kt`

This document explains the derivation of the following constants defined in `SettingsScreen.kt`:

* `LABEL_WIDTH_RATIO`
* `LABEL_TOP_MARGIN_RATIO`
* `INSCRIBED_LENGTH_RATIO`

## Assumptions

![Geometry used to derive the display and header ratios](fig/settings-screen-constants.png)

* The display area is a circle with diameter `d` and center $O$.
* Quadrilateral $ABCD$ is a square inscribed in the display circle.
* Rectangle $EFGH$ represents the label area and has vertices $E$ and $H$ on the circumference of
  the display circle.
* Sides $EH$ and $AD$ are parallel, and the angle between the horizontal line passing through $O$
  and the radii $OE$ and $OH$ is $60^\circ$ (equivalently, $\triangle OEH$ is an equilateral
  triangle with $\angle EOH = 60^\circ$).
* The ratio of the side length $EH$ to $EF$ (or $GH$) is $5:1$.
* Point $P$ is the foot of the perpendicular from $O$ to $EH$, and point $Q$ is the topmost point of
  the display circle (lying on the extension of $OP$).
* Rectangle $IJKL$ represents the sub-label area, with its top side $IL$ lying on the same line
  as $FG$, $IL = AD$, and $IJ = EF$.

`LABEL_WIDTH_RATIO` is the ratio of the side length $EH$ to the diameter `d` of the display circle.

`LABEL_TOP_MARGIN_RATIO` is the ratio of the top margin $PQ$ to the diameter `d` of the display
circle.

`INSCRIBED_LENGTH_RATIO` is the ratio of the side length $AB$ of the inscribed square $ABCD$ to the
diameter `d` of the display circle.

## Rectangle $EFGH$

Since $E$ and $H$ lie on the circumference of the display circle,

$$
\begin{aligned}
OE = OH = \frac{ 1 }{ 2 } d\\
\end{aligned}
$$

Triangle $OPE$ is a right triangle with $\angle OEP = 60^\circ$ (and $\angle POE = 30^\circ$).

Therefore,

$$
\begin{aligned}
PE &= OE \cos 60^\circ\\
&= \frac{ 1 }{ 2 } d \cdot \frac{ 1 }{ 2 }\\
&= \frac{ 1 }{ 4 } d\\
\end{aligned}
$$

Since $O$ is the center of the circle and $OP$ is perpendicular to chord $EH$, $OP$ bisects $EH$, so

$$
\begin{aligned}
EH &= 2 \cdot PE\\
&= \frac{ 1 }{ 2 } d\\
\end{aligned}
$$

Thus, `LABEL_WIDTH_RATIO` is given by

$$
\begin{aligned}
\frac{ 1 }{ 2 } = 0.5\\
\end{aligned}
$$

Next, calculate the vertical distance $OP$:

$$
\begin{aligned}
OP &= OE \sin 60^\circ\\
&= \frac{ 1 }{ 2 } d \cdot \frac{ \sqrt{ 3 } }{ 2 }\\
&= \frac{ \sqrt{ 3 } }{ 4 } d\\
\end{aligned}
$$

Since $Q$ lies at the top of the display circle,

$$
\begin{aligned}
OQ = \frac{ 1 }{ 2 } d\\
\end{aligned}
$$

Therefore, the top margin $PQ$ is

$$
\begin{aligned}
PQ &= OQ - OP\\
&= \frac{ 1 }{ 2 } d - \frac{ \sqrt{ 3 } }{ 4 } d\\
&= \frac{ 2 - \sqrt{ 3 } }{ 4 } d\\
\end{aligned}
$$

Thus, `LABEL_TOP_MARGIN_RATIO` is given by

$$
\begin{aligned}
\frac{ 2 - \sqrt{ 3 } }{ 4 } \approx 0.0669872981077806...\\
\end{aligned}
$$

## Quadrilateral $ABCD$

$ABCD$ is a square inscribed in the display circle, so its diagonal $BD$ is equal to the diameter
`d` of the display circle.

For a square, the diagonal is $\sqrt{2}$ times the side length:

$$
\begin{aligned}
BD = \sqrt{ 2 } \cdot AD\\
\end{aligned}
$$

Therefore,

$$
\begin{aligned}
AD = \frac{ 1 }{ \sqrt{ 2 } } d\\
\end{aligned}
$$

Since all sides of $ABCD$ have the same length,

$$
\begin{aligned}
AB = BC = CD = AD = \frac{ 1 }{ \sqrt{ 2 } } d\\
\end{aligned}
$$

Thus, `INSCRIBED_LENGTH_RATIO` is given by

$$
\begin{aligned}
\frac{ 1 }{ \sqrt{ 2 } } \approx 0.7071067811865475...\\
\end{aligned}
$$

## Rectangle $IJKL$

The side lengths of $EFGH$ and $IJKL$ satisfy

$$
\begin{aligned}
IJ = EF = \frac{ 1 }{ 5 } EH = \frac{ 1 }{ 10 } d\\
\end{aligned}
$$

Because $IL$ lies on the same line as $FG$, the vertical distance from the center $O$ to $IL$ is

$$
\begin{aligned}
OP - EF = \left (\frac{ \sqrt{ 3 } }{ 4 } - \frac{ 1 }{ 10 } \right) d \approx 0.33301270...\, d\\
\end{aligned}
$$

Meanwhile, the vertical distance from $O$ to the top side $AD$ of the inscribed square $ABCD$ is

$$
\begin{aligned}
\frac{ 1 }{ 2 } AB = \frac{ 1 }{ 2\sqrt{ 2 } } d \approx 0.35355339...\, d\\
\end{aligned}
$$

Since $\frac{ \sqrt{ 3 } }{ 4 } - \frac{ 1 }{ 10 } < \frac{ 1 }{ 2\sqrt{ 2 } }$, side $IL$ lies
inside the inscribed square $ABCD$, ensuring that rectangle $IJKL$ fits completely within the
display circle even with width $IL = AB$.

## Summary

The mathematical values of the ratios are:

* `LABEL_WIDTH_RATIO`:

$$
\begin{aligned}
\frac{ 1 }{ 2 } = 0.5\\
\end{aligned}
$$

* `LABEL_TOP_MARGIN_RATIO`:

$$
\begin{aligned}
\frac{ 2 - \sqrt{ 3 } }{ 4 } \approx 0.0669872981077806...\\
\end{aligned}
$$

* `INSCRIBED_LENGTH_RATIO`:

$$
\begin{aligned}
\frac{ 1 }{ \sqrt{ 2 } } \approx 0.7071067811865475...\\
\end{aligned}
$$

The application stores these values as `Float`, so the values are rounded to `Float` precision in
the source code:

```kotlin
private const val LABEL_WIDTH_RATIO: Float = 0.5f
private const val LABEL_TOP_MARGIN_RATIO: Float = 0.0669873f
private const val INSCRIBED_LENGTH_RATIO: Float = 0.70710677f
```
