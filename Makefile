SBT = sbt

compile:
	$(SBT) compile

clean:
	$(SBT) clean

test:
	$(SBT) test

scalafmtAll:
	$(SBT) scalafmtAll

all: clean build test

tools-assembly:
	$(SBT) tools-assembly

morphologicalengine-ui-run:
	$(SBT) morphologicalengine-ui-run

fontawesome-app-run:
	$(SBT) fontawesome-app-run

keyboard-app-run:
	$(SBT) keyboard-app-run

examples-generator-app-run:
	$(SBT) examples-generator-app-run

examples-generator-ui-assembly:
	$(SBT) examples-generator-ui-assembly
