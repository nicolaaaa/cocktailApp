# 🍹 Cocktail Dispenser Android

Android application for controlling an automated cocktail dispenser using an Arduino.

## Demo

<p align="center">
  <img src="screenshots/screenshot1.png" alt="Cocktail Selection" width="23%">
  <img src="screenshots/screenshot2.png" alt="Recipe Display" width="23%">
  <img src="screenshots/screenshot3.png" alt="Spin the Wheel" width="23%">
  <img src="screenshots/screenshot4.png" alt="Dispensing" width="23%">
</p>

## Features

Android application for preparing cocktails with an Arduino-controlled dispenser.

- Browse and select cocktails from a recipe database.
- Store and manage cocktail recipes.
- Spin the Wheel feature for random cocktail selection.
- Automatically dispense cocktails based on their recipes.
- Control up to six pumps connected to an Arduino.
- Activate pumps sequentially with configurable dispensing times.
- USB communication between the Android device and Arduino.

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
- Up to six liquid pumps

## Communication

The Android application communicates with the Arduino over USB Serial (9600 baud). Each pump is controlled individually, with the dispensing duration defined by the selected cocktail's recipe.
