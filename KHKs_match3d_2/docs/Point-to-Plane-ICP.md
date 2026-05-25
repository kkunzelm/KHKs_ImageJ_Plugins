# Point-to-Plane ICP Algorithm

## Overview

The Point-to-Plane ICP (Iterative Closest Point) algorithm is an alternative to the classical Point-to-Point ICP for 3D surface registration. While Point-to-Point ICP minimizes the sum of squared Euclidean distances between corresponding points, Point-to-Plane ICP minimizes the sum of squared distances measured **along the surface normal** at each model point.

This approach was described by Peter Neugebauer in his 1991 thesis "Feinjustierung von Tiefenbildern" and independently by Chen & Medioni (1992). It is particularly effective for registering smooth surfaces where tangential sliding is common.

## Why Point-to-Plane?

### The Sliding Problem

Consider two flat surfaces that need to be aligned. With Point-to-Point ICP, every small tangential displacement creates a distance penalty, even though the surfaces are actually in perfect contact. This leads to:

- Slow convergence (many iterations needed)
- Sensitivity to initial alignment
- Oscillation around the optimal solution

### Point-to-Plane Advantage

Point-to-Plane ICP only penalizes displacement **perpendicular to the surface**. Points can "slide" along the surface without penalty, which:

- Converges faster (often 5-10x fewer iterations)
- Is more robust to initial misalignment
- Better handles smooth, continuous surfaces

## Mathematical Formulation

### Transformation Model

The algorithm uses a 6-DOF (degrees of freedom) rigid body transformation with:

- **Rotation**: Parameterized by ZYX Euler angles (α, β, γ)
- **Translation**: Vector (tx, ty, tz)

The rotation matrix R is computed as:

```
R = Rz(α) · Ry(β) · Rx(γ)
```

Where:
- Rz(α): Rotation around Z-axis by angle α
- Ry(β): Rotation around Y-axis by angle β
- Rx(γ): Rotation around X-axis by angle γ

The full rotation matrix expands to:

```
R = | cos(α)cos(β)   cos(α)sin(β)sin(γ)-sin(α)cos(γ)   cos(α)sin(β)cos(γ)+sin(α)sin(γ) |
    | sin(α)cos(β)   sin(α)sin(β)sin(γ)+cos(α)cos(γ)   sin(α)sin(β)cos(γ)-cos(α)sin(γ) |
    | -sin(β)        cos(β)sin(γ)                       cos(β)cos(γ)                     |
```

### Point Transformation

A data point **p** is transformed to **p'** by:

```
p' = R · p + t
```

Where **t** = (tx, ty, tz) is the translation vector.

### Point-to-Plane Error Metric

For each correspondence pair:
- **p'**: Transformed data point
- **q**: Corresponding model point (found via nearest neighbor search)
- **n**: Surface normal at **q**

The point-to-plane residual is:

```
r = n · (p' - q)
```

This is the signed distance from p' to the tangent plane at q.

The total error to minimize is:

```
E = Σ [n_i · (p'_i - q_i)]²
```

### Linearization (Small Angle Approximation)

For small rotation angles, we can linearize the transformation. The change in a transformed point due to small parameter changes (δα, δβ, δγ, δtx, δty, δtz) is approximately:

```
Δp' ≈ (δα, δβ, δγ) × p' + (δtx, δty, δtz)
```

Where × denotes the cross product (rotation contribution).

### Jacobian Matrix

For each point pair, we compute a row of the Jacobian matrix. Given the residual:

```
r = n · (p' - q)
```

The partial derivatives with respect to the 6 parameters form the Jacobian row:

```
J = [∂r/∂γ, ∂r/∂β, ∂r/∂α, ∂r/∂tx, ∂r/∂ty, ∂r/∂tz]
```

For the linearized model:

```
J = [(p' × n)_x, (p' × n)_y, (p' × n)_z, n_x, n_y, n_z]
```

Where:
- `(p' × n)` is the cross product of the transformed point with the normal
- The first three components correspond to rotations around X, Y, Z
- The last three components are simply the normal vector (translation derivatives)

### Normal Equations

Collecting all point pairs, we build the normal equations:

```
A · δ = b
```

Where:
- **A** is a 6×6 symmetric positive semi-definite matrix
- **δ** = (δγ, δβ, δα, δtx, δty, δtz) is the parameter update vector
- **b** is a 6×1 vector

For each point pair i:

```
A += J_i^T · J_i
b -= J_i^T · r_i
```

Or equivalently:

```
A += row · row^T
b -= row · residual
```

### Solving the System

The 6×6 system is solved using **Cholesky decomposition**:

1. Decompose A = L · L^T where L is lower triangular
2. Solve L · y = b (forward substitution)
3. Solve L^T · δ = y (back substitution)

Cholesky is preferred because:
- A is symmetric positive semi-definite by construction
- It's numerically stable
- It's faster than general LU decomposition

## Surface Normal Computation

### From Heightmap Data

For 2.5D data (heightmaps where z = f(x,y)), surface normals are computed using **central differences**:

```
∂z/∂x = (z[row, col+1] - z[row, col-1]) / (2 · pixel_size_x)
∂z/∂y = (z[row+1, col] - z[row-1, col]) / (2 · pixel_size_y)
```

The unnormalized normal vector is:

```
n_raw = (-∂z/∂x, -∂z/∂y, 1)
```

After normalization:

```
n = n_raw / ||n_raw||
```

### Handling Boundaries

At image boundaries, central differences are not possible. The implementation:
- Clamps coordinates to valid range
- Falls back to forward/backward differences if needed
- Uses a default normal (0, 0, 1) if computation fails

### Handling Invalid Data

For NaN values in the heightmap (undefined/shadow regions):
- Skip normal computation
- Use default upward-pointing normal
- These points may be filtered out by outlier rejection

## Rotation Representation

The Point-to-Plane ICP algorithm supports two rotation representation modes, selectable in the Match3D Control Panel when using the Point-to-Plane algorithm.

### Euler Angles (Approximation)

The original implementation uses ZYX Euler angles with **direct angle addition** for incremental updates:

```
α_new = α + δα
β_new = β + δβ
γ_new = γ + δγ
```

This is a **small-angle approximation** that works well when:
- The damping mechanism limits step sizes (default: 10° threshold)
- Initial alignment is already good (after landmark pre-alignment)
- Updates per iteration are small

**Advantages:**
- Computationally simple
- Lower overhead per iteration
- Well-tested original behavior

**Limitations:**
- Approximation error grows with rotation magnitude
- May require more iterations for large misalignments
- Subject to gimbal lock at β = ±90°

### Quaternion (Exact Composition)

The quaternion mode uses **unit quaternions** for mathematically exact rotation composition:

```
q_new = q_delta × q_current
```

Where:
- `q_current` is the current rotation as a quaternion
- `q_delta` is the incremental rotation converted from the axis-angle update
- `×` denotes quaternion multiplication (Hamilton product)

**Mathematical Details:**

1. **Incremental rotation to quaternion**: The linearized update (δγ, δβ, δα) is interpreted as an axis-angle vector:
   ```
   angle = √(δγ² + δβ² + δα²)
   axis = (δγ, δβ, δα) / angle

   q_delta = (axis × sin(angle/2), cos(angle/2))
   ```

2. **Quaternion multiplication** (Hamilton product):
   ```
   q1 × q2 = (w1*x2 + x1*w2 + y1*z2 - z1*y2,
              w1*y2 - x1*z2 + y1*w2 + z1*x2,
              w1*z2 + x1*y2 - y1*x2 + z1*w2,
              w1*w2 - x1*x2 - y1*y2 - z1*z2)
   ```

3. **Composition order**: `q_new = q_delta × q_current` applies the incremental rotation in the world frame, which matches the Jacobian derivation.

**Advantages:**
- Mathematically exact rotation composition
- No gimbal lock issues
- More accurate for larger rotation updates
- Potentially faster convergence (more accurate steps)

**When to use Quaternion mode:**
- Large initial misalignment (>15° rotations expected)
- Near gimbal lock situations (pitch ≈ ±90°)
- When maximum accuracy is required
- When relaxing damping for faster convergence

### Approximation Error Analysis

The error introduced by Euler angle addition vs. exact composition:

| Rotation Magnitude | Euler Angle Error | Impact |
|--------------------|-------------------|--------|
| 1° | ~0.02% | Negligible |
| 5° | ~0.4% | Minor |
| 10° | ~1.5% | Noticeable |
| 20° | ~6% | Significant |
| 45° | ~30% | Severe |

With the default damping (10° threshold × 0.1 factor ≈ 1° effective), both modes produce nearly identical results. The difference becomes significant when:
- Damping is disabled or relaxed
- Initial misalignment requires large corrections
- High precision is critical

### Algorithm Flow Comparison

**Euler Angles mode:**
```
1. Solve normal equations → δ = [δγ, δβ, δα, δtx, δty, δtz]
2. Apply damping if needed
3. Direct addition: γ += δγ, β += δβ, α += δα
4. Build rotation matrix from Euler angles
```

**Quaternion mode:**
```
1. Solve normal equations → δ = [δγ, δβ, δα, δtx, δty, δtz]
2. Apply damping if needed
3. Convert (δγ, δβ, δα) to incremental quaternion q_delta
4. Compose: q_new = q_delta × q_current
5. Convert quaternion to rotation matrix
6. Extract Euler angles (for display only)
```

## Convergence and Damping

### Convergence Criteria

The algorithm terminates when any of these conditions is met:

1. **RMS threshold**: Root mean square error < 10⁻⁶
2. **Relative change**: |E_new - E_old| / E_new < 10⁻⁶
3. **Maximum iterations**: 100 iterations reached

### Damping Strategy

Large parameter updates can cause divergence, especially early in registration. The implementation applies damping when:

- **Rotation magnitude** > 10° per iteration
- **Translation magnitude** > 50mm per iteration

When damping is triggered, all parameter updates are scaled by 0.1:

```
δ_damped = 0.1 · δ
```

This ensures stable convergence even with poor initial alignment.

## Outlier Rejection

Point-to-Plane ICP in Match3D supports all the same outlier rejection methods as Point-to-Point ICP:

| Method | Description |
|--------|-------------|
| **Clamp** | Reject if distance > k × median |
| **Standard Deviation** | Reject if distance > mean + k × stdDev |
| **Percentile Clip** | Keep only the best N% of correspondences |
| **Sparse** | Use every Nth point for speed |
| **Unique** | One-to-one correspondences only |

These are applied after finding correspondences and before building the normal equations.

## Algorithm Summary

```
ALGORITHM Point-to-Plane ICP

INPUT:
  Model points M = {m_1, ..., m_n} with normals N = {n_1, ..., n_n}
  Data points D = {d_1, ..., d_m}
  Initial transformation (R_0, t_0)
  Rotation representation mode (EULER_ANGLES or QUATERNION)

OUTPUT:
  Final transformation (R, t)

1. Initialize transformation state:
   IF mode == QUATERNION:
     q = matrixToQuaternion(R_0)
   ELSE:
     (α, β, γ) = extractEulerAngles(R_0)
   (tx, ty, tz) = t_0

2. REPEAT:
   a. Build R from current state (quaternion or Euler angles)

   b. Transform data points: p'_i = R · d_i + t

   c. Find correspondences: For each p'_i, find nearest m_j in M

   d. Apply outlier rejection

   e. Build normal equations:
      A = 0 (6×6 matrix)
      b = 0 (6×1 vector)
      FOR each valid correspondence (p'_i, m_j, n_j):
        residual = n_j · (p'_i - m_j)
        row = [(p'_i × n_j), n_j]
        A += row · row^T
        b -= row · residual

   f. Solve A · δ = b using Cholesky decomposition

   g. Apply damping if needed

   h. Update rotation:
      IF mode == QUATERNION:
        q_delta = axisAngleToQuaternion(δ[0:3])
        q = q_delta × q  (exact composition)
      ELSE:
        (γ, β, α) += δ[0:3]  (approximation)

   i. Update translation: (tx, ty, tz) += δ[3:6]

   j. Compute RMS error

3. UNTIL converged or max iterations

4. RETURN 4×4 transformation matrix
```

## Comparison: Point-to-Point vs Point-to-Plane

| Aspect | Point-to-Point | Point-to-Plane |
|--------|----------------|----------------|
| **Error metric** | Euclidean distance | Distance along normal |
| **Convergence** | Slower | Faster (5-10x) |
| **Smooth surfaces** | May oscillate | Handles well |
| **Sharp features** | Good | May slide |
| **Computation** | SVD per iteration | 6×6 linear system |
| **Normals required** | No | Yes |
| **Best for** | Feature-rich surfaces | Smooth surfaces |

### When to Use Which

**Use Point-to-Point when:**
- Surfaces have distinct features (edges, corners)
- Normal computation is unreliable
- Initial alignment is very good

**Use Point-to-Plane when:**
- Surfaces are smooth and continuous
- Tangential sliding is expected
- Faster convergence is needed
- Heightmap data with reliable normals

## Implementation Details

### Class: `ICPPointToPlane.java`

Key methods:

| Method | Description |
|--------|-------------|
| `init()` | Initialize with point clouds and initial transform |
| `setModelHeightmap()` | Provide heightmap for normal computation |
| `runICP()` | Main iteration loop, returns 4×4 matrix |
| `findCorrespondences()` | KD-tree nearest neighbor search |
| `solveNormalEquations()` | Build and solve 6×6 system |
| `solveCholesky()` | Cholesky decomposition solver |
| `computeRMS()` | Point-to-plane RMS error |
| `matrixToQuaternion()` | Convert rotation matrix to unit quaternion |
| `quaternionToMatrix()` | Convert unit quaternion to rotation matrix |
| `axisAngleToQuaternion()` | Convert incremental rotation to quaternion |
| `multiplyQuaternions()` | Compose two quaternion rotations |

### Class: `RotationRepresentation.java`

Enum defining the rotation representation modes:

| Value | Description |
|-------|-------------|
| `EULER_ANGLES` | Uses ZYX Euler angles with direct addition (approximation) |
| `QUATERNION` | Uses unit quaternions with exact composition |

### Integration with Match3D

The algorithm type and rotation representation are selected via:

1. **Dialog**: "Algorithm" dropdown selects `POINT_TO_POINT` or `POINT_TO_PLANE`
2. **Dialog**: "Rotation" dropdown selects `EULER_ANGLES` or `QUATERNION` (enabled only for Point-to-Plane)
3. **ParameterICP**: `algorithmType` and `rotationRepresentation` fields
4. **ICPAlgorithmType**: Enum with `POINT_TO_POINT` and `POINT_TO_PLANE`
5. **RotationRepresentation**: Enum with `EULER_ANGLES` and `QUATERNION`

The rotation representation setting only affects the Point-to-Plane algorithm. Point-to-Point ICP always uses SVD-based exact rotation estimation.

## References

1. **Neugebauer, P.** (1991). "Feinjustierung von Tiefenbildern." Diploma thesis, Universität Bonn.

2. **Chen, Y. & Medioni, G.** (1992). "Object modelling by registration of multiple range images." Image and Vision Computing, 10(3), 145-155.

3. **Besl, P.J. & McKay, N.D.** (1992). "A Method for Registration of 3-D Shapes." IEEE Transactions on Pattern Analysis and Machine Intelligence, 14(2), 239-256.

4. **Low, K.L.** (2004). "Linear Least-Squares Optimization for Point-to-Plane ICP Surface Registration." Technical Report TR04-004, University of North Carolina at Chapel Hill.

5. **Rusinkiewicz, S. & Levoy, M.** (2001). "Efficient Variants of the ICP Algorithm." Proceedings of 3DIM, 145-152.

## Appendix: Rotation Matrix Derivation

### Individual Rotation Matrices

```
Rx(γ) = | 1    0       0     |
        | 0  cos(γ) -sin(γ)  |
        | 0  sin(γ)  cos(γ)  |

Ry(β) = | cos(β)   0  sin(β) |
        |   0      1    0    |
        | -sin(β)  0  cos(β) |

Rz(α) = | cos(α) -sin(α)  0 |
        | sin(α)  cos(α)  0 |
        |   0       0     1 |
```

### ZYX Euler Angle Extraction

Given rotation matrix R, extract angles:

```
β = asin(-R[2,0])

if |cos(β)| > ε:  (no gimbal lock)
    α = atan2(R[1,0], R[0,0])
    γ = atan2(R[2,1], R[2,2])
else:  (gimbal lock)
    α = 0
    γ = atan2(-R[1,2], R[1,1])
```

## Appendix: Cholesky Decomposition

For a symmetric positive definite matrix A, find lower triangular L such that A = L·L^T:

```
for i = 0 to n-1:
    for j = 0 to i:
        sum = A[i,j]
        for k = 0 to j-1:
            sum -= L[i,k] * L[j,k]
        if i == j:
            L[i,j] = sqrt(sum)
        else:
            L[i,j] = sum / L[j,j]
```

Numerical stability is ensured by adding small regularization (10⁻¹⁰) if diagonal becomes non-positive.

## Appendix: Quaternion Mathematics

### Unit Quaternion Representation

A unit quaternion q = (x, y, z, w) represents a 3D rotation where:
- `(x, y, z)` is the vector part (imaginary components)
- `w` is the scalar part (real component)
- Constraint: `x² + y² + z² + w² = 1`

### Rotation Matrix to Quaternion (Shepperd's Method)

```
trace = R[0,0] + R[1,1] + R[2,2]

if trace > 0:
    s = 0.5 / sqrt(trace + 1)
    w = 0.25 / s
    x = (R[2,1] - R[1,2]) * s
    y = (R[0,2] - R[2,0]) * s
    z = (R[1,0] - R[0,1]) * s
else if R[0,0] > R[1,1] and R[0,0] > R[2,2]:
    s = 2 * sqrt(1 + R[0,0] - R[1,1] - R[2,2])
    w = (R[2,1] - R[1,2]) / s
    x = 0.25 * s
    y = (R[0,1] + R[1,0]) / s
    z = (R[0,2] + R[2,0]) / s
else if R[1,1] > R[2,2]:
    s = 2 * sqrt(1 + R[1,1] - R[0,0] - R[2,2])
    w = (R[0,2] - R[2,0]) / s
    x = (R[0,1] + R[1,0]) / s
    y = 0.25 * s
    z = (R[1,2] + R[2,1]) / s
else:
    s = 2 * sqrt(1 + R[2,2] - R[0,0] - R[1,1])
    w = (R[1,0] - R[0,1]) / s
    x = (R[0,2] + R[2,0]) / s
    y = (R[1,2] + R[2,1]) / s
    z = 0.25 * s

normalize(q)
```

### Quaternion to Rotation Matrix

```
R[0,0] = 1 - 2(y² + z²)    R[0,1] = 2(xy - zw)      R[0,2] = 2(xz + yw)
R[1,0] = 2(xy + zw)        R[1,1] = 1 - 2(x² + z²)  R[1,2] = 2(yz - xw)
R[2,0] = 2(xz - yw)        R[2,1] = 2(yz + xw)      R[2,2] = 1 - 2(x² + y²)
```

### Axis-Angle to Quaternion

Given rotation axis `a = (ax, ay, az)` (unit vector) and angle θ:

```
q = (ax * sin(θ/2), ay * sin(θ/2), az * sin(θ/2), cos(θ/2))
```

For incremental rotations (δγ, δβ, δα) interpreted as axis-angle:

```
angle = sqrt(δγ² + δβ² + δα²)
if angle ≈ 0:
    q = (0, 0, 0, 1)  // identity
else:
    axis = (δγ, δβ, δα) / angle
    q = (axis * sin(angle/2), cos(angle/2))
```

### Quaternion Multiplication (Hamilton Product)

For q₁ = (x₁, y₁, z₁, w₁) and q₂ = (x₂, y₂, z₂, w₂):

```
q₁ × q₂ = (
    w₁x₂ + x₁w₂ + y₁z₂ - z₁y₂,
    w₁y₂ - x₁z₂ + y₁w₂ + z₁x₂,
    w₁z₂ + x₁y₂ - y₁x₂ + z₁w₂,
    w₁w₂ - x₁x₂ - y₁y₂ - z₁z₂
)
```

**Composition order**: To apply rotation q₁ after q₂, compute q₁ × q₂.

For world-frame incremental rotations (as used in Point-to-Plane ICP):
```
q_new = q_delta × q_current
```

### Advantages of Quaternions

1. **No gimbal lock**: Euler angles have singularities at ±90° pitch
2. **Compact representation**: 4 numbers vs. 9 for rotation matrix
3. **Stable interpolation**: SLERP provides smooth rotation interpolation
4. **Numerically stable**: Easy to renormalize to unit length
5. **Exact composition**: Multiplication is mathematically exact (no linearization error)
