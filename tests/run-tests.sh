#!/bin/bash
set -e
cd "$(dirname "$0")/.."
export JAVA_HOME=$HOME/workspace/tools/jdk-21
export PATH=$JAVA_HOME/bin:$PATH
mkdir -p /tmp/invoice-test-classes
javac -encoding UTF-8 -d /tmp/invoice-test-classes \
  app/src/main/java/com/alaataheri/invoicephone/PhoneExtractor.java \
  app/src/main/java/com/alaataheri/invoicephone/ConfirmTracker.java \
  app/src/main/java/com/alaataheri/invoicephone/DigitVoter.java \
  app/src/main/java/com/alaataheri/invoicephone/BackNavigation.java \
  app/src/main/java/com/alaataheri/invoicephone/LastResult.java \
  app/src/main/java/com/alaataheri/invoicephone/HistoryLog.java \
  app/src/main/java/com/alaataheri/invoicephone/RevealTimer.java \
  app/src/main/java/com/alaataheri/invoicephone/JsonMini.java \
  app/src/main/java/com/alaataheri/invoicephone/UpdateChecker.java \
  app/src/main/java/com/alaataheri/invoicephone/DataBackup.java \
  tests/PhoneExtractorTest.java \
  tests/ConfirmTrackerTest.java \
  tests/DigitVoterTest.java \
  tests/BackNavigationTest.java \
  tests/LastResultTest.java \
  tests/HistoryLogTest.java \
  tests/RevealTimerTest.java \
  tests/UpdateCheckerTest.java \
  tests/DataBackupTest.java
java -cp /tmp/invoice-test-classes PhoneExtractorTest
java -cp /tmp/invoice-test-classes ConfirmTrackerTest
java -cp /tmp/invoice-test-classes DigitVoterTest
java -cp /tmp/invoice-test-classes BackNavigationTest
java -cp /tmp/invoice-test-classes LastResultTest
java -cp /tmp/invoice-test-classes HistoryLogTest
java -cp /tmp/invoice-test-classes RevealTimerTest
java -cp /tmp/invoice-test-classes UpdateCheckerTest
java -cp /tmp/invoice-test-classes DataBackupTest
