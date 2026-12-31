# 🍹 Cocktail Dispenser Android

Android application for controlling an automated cocktail dispenser using an Arduino.



## 📱 App Screenshots

<p align="center">
  <img src="./screenshots/screenshot1.png" alt="Cocktail Selection" width="23%">
  <img src="screenshots/screen_new (6).png" alt="Recipe Display" width="23%">
  <img src="screenshots/screen_new (3).png" alt="Spin the Wheel" width="23%">
  <img src="screenshots/screenshot4.png" alt="Dispensing" width="23%">
</p>

---

## 🆕 Latest Updates

**Recipe and ingredient management**
- Improved ingredient assignment to pumps.
- Added ingredient and dispensing-time information to the recipe menu.
- Sorted recipes by ID.

![Latest cocktail menu](screenshots/screen_new (2).png)
![Latest cocktail menu](screenshots/screen_new (5).png)

**Recipe preparation flow**
- Added individual preparation instructions before dispensing.
- Added finishing instructions after dispensing.
- Prevented other app actions while a cocktail is being prepared.

![Latest preparation screen](screenshots/screen_new (7).png)
![Latest preparation screen](screenshots/screen_new (1).png)

**New slot machine**
- Replaced the previous spinning wheel with a slot machine.
- Added a lever animation and spinning reels.
- Added result buttons for mixing or trying again.

![Latest slot machine](screenshots/screen_new (4).png)

---

## ✨ Features

- **Cocktail menu** – Browse available recipes.
- **Slot machine** – Randomly select a cocktail.
- **Recipe management** – Create, edit and delete recipes.
- **Ingredient management** – Configure ingredients and assign them to pumps.
- **Automatic dispensing** – Control an Arduino-based pump system via USB.
- **Preparation instructions** – Display instructions before and after dispensing.
- **Statistics** – Keep track of prepared cocktails.
- **Different themes** – Switch between available app designs.

---

## 🔧 Hardware

- Android device
- Arduino Uno
- Relay module
- Up to 8 pumps
- USB connection between Android device and Arduino

---

## 📦 Installation

1. Download the latest APK from the `app/` folder.
2. Transfer it to your Android device.
3. Allow installation from unknown sources if necessary.
4. Install and launch Cocktail Receiver.
5. Connect the Arduino via USB.

---

## 📋 Project Status

<badge color="success">Active development</badge>

The application is being continuously improved. New features, hardware integrations and UI updates are added regularly.

## Technologies

- Kotlin
- Android Studio
- Android Room Database
- Arduino Uno
- USB Serial Communication
- Material Design

## Hardware

- Android smartphone with USB OTG support
- Arduino Uno R3
- Relay module
- Up to eight liquid pumps

## Communication

The Android application communicates with the Arduino over USB Serial (9600 baud). Each pump is controlled individually, with the dispensing duration defined by the selected cocktail's recipe.
