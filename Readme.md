# 📱 Custom Object Detection App (YOLO-based)

## 🚀 Overview

This project demonstrates a **Custom Object Detection system** built using **Deep Learning (YOLO architecture)** and deployed on **Android using TensorFlow Lite**.

The app supports:

* 📷 Real-time object detection using camera
* 🖼️ Image-based detection from gallery
* 🔁 Dynamic model switching (Pretrained vs Custom model)
* 📦 Bounding box visualization with labels and confidence

---

## 🧠 Deep Learning Concept Used

This project uses **Convolutional Neural Networks (CNNs)** through the YOLO (You Only Look Once) architecture.

### Key Concepts:

* **Convolution Layers** → Feature extraction (edges, shapes, textures)
* **Backbone** → Learns hierarchical image features
* **Detection Head** → Predicts:

    * Bounding boxes (x, y, w, h)
    * Class probabilities
* **Loss Function** → Combines localization + classification loss
* **Non-Max Suppression (NMS)** → Removes duplicate overlapping boxes

---

## 🏗️ Project Architecture

```text
Dataset → Training (YOLOv8) → Export (TFLite) → Android Inference
```

---

## 📂 Features

### 🔹 1. Custom Model (animals.tflite)

* Trained on a small dataset (cats & dogs)
* Uses bounding box annotations
* Lightweight for mobile inference

### 🔹 2. Pretrained Model (yolo.tflite)

* General-purpose object detection
* Used for comparison

### 🔹 3. Model Switching

* Toggle between:

    * Custom Model
    * Pretrained Model

---

## 📊 Dataset

* Format: **YOLOv8 format**
* Structure:

```text
train/
  images/
  labels/
valid/
  images/
  labels/
test/
  images/
  labels/
```

* Labels example:

```text
class_id x_center y_center width height
```

---

## 🧪 Model Training (Google Colab)

### 🔧 Steps:

```python
# Install
!pip install ultralytics

# Load model
from ultralytics import YOLO
model = YOLO("yolov8s.pt")

# Train
model.train(
    data="data.yaml",
    epochs=25,
    imgsz=640
)

# Validate
model.val()

# Predict
model.predict(source="test/images", save=True)

# Export
model.export(format="tflite")
```

---

## 📦 Model Export

* Output file:

```text
best.tflite
```

* Used inside Android app (`assets/` folder)

---

## 📱 Android Implementation

### 🔹 1. Model Integration

```text
assets/
  animals.tflite
  animals.txt
  yolo.tflite
  yolo.txt
```

---

### 🔹 2. Image Processing Pipeline

1. Capture frame (CameraX / Gallery)
2. Resize to model input (640x640)
3. Normalize pixels (0–1)
4. Run inference using TFLite
5. Parse output tensor
6. Apply Non-Max Suppression
7. Render bounding boxes

---

### 🔹 3. Detection Output

Each detection includes:

* Bounding box (x1, y1, x2, y2)
* Class label
* Confidence score

---

## 🎥 Real-Time Detection (Camera)

* Uses **CameraX ImageAnalysis**
* Converts frames to Bitmap
* Runs inference continuously
* Displays overlay on screen

---

## 🖼️ Image Detection

* Select image from gallery
* Run model inference
* Display bounding boxes

---

## 🔁 Model Switching (Key Feature)

Users can switch between models dynamically:

* **Custom Model → animals.tflite**
* **Pretrained Model → yolo.tflite**

This demonstrates:

* Model generalization vs specialization
* Real-world ML comparison

---

## ⚙️ Optimization

* GPU delegate (if supported)
* Multi-threaded inference
* Efficient bitmap handling
* Reduced model size (TFLite)

---

## ⚠️ Challenges Faced

* Output tensor parsing differences (YOLOv5 vs YOLOv8)
* Camera frame conversion issues
* Multiple detections (handled via NMS)
* Small dataset → limited accuracy

---

## 📈 Future Improvements

* Increase dataset size
* Add more classes
* Improve model accuracy
* Use quantized models
* Add tracking (object tracking)

---

## 🎯 Conclusion

This project successfully demonstrates:

✔ Custom Deep Learning model training
✔ Real-time object detection
✔ Mobile deployment using TensorFlow Lite
✔ Practical understanding of CNN & YOLO

---

## 🧠 Viva Ready Explanation

> “This project uses a YOLO-based deep learning model built on CNN architecture to detect objects using bounding box regression and classification. The model was trained on a custom dataset and deployed on Android using TensorFlow Lite for real-time inference.”

---

## 👨‍💻 Tech Stack

* Kotlin (Android)
* Jetpack Compose
* CameraX
* TensorFlow Lite
* YOLOv8 (Ultralytics)
* Google Colab

---

## 📌 Author

Atharv Yadav
B.Tech CSE (AI/ML)

---
