# 🍹 Cocktail Dispenser Android

Android application for controlling an automated cocktail dispenser using an Arduino.



## 📱 App Screenshots

| Main screen | Cocktail menu | New Recipies | Cocktail |
|---|---|---|---|
| ![Main screen](./screenshots/screenshot1.png) | ![Cocktail menu](screenshots/screen_new_3.jpeg) | ![New Recipies](screenshots/screen_new_6.jpeg) | ![Animation](screenshots/screenshot4.png) |
---

## 🆕 Latest Updates

**Recipe and ingredient management**
- Improved ingredient assignment to pumps.
- Added ingredient and dispensing-time information to the recipe menu.
- Sorted recipes by ID.

![Latest cocktail menu](screenshots/screen_new_2.jpeg)
![Latest cocktail menu](screenshots/screen_new_5.jpeg)

**Recipe preparation flow**
- Added individual preparation instructions before dispensing.
- Added finishing instructions after dispensing.
- Prevented other app actions while a cocktail is being prepared.

![Latest preparation screen](screenshots/screen_new_7.jpeg)
![Latest preparation screen](screenshots/screen_new_1.jpeg)

**New slot machine**
- Replaced the previous spinning wheel with a slot machine.
- Added a lever animation and spinning reels.
- Added result buttons for mixing or trying again.

![Latest slot machine](screenshots/screen_new_4.jpeg)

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
