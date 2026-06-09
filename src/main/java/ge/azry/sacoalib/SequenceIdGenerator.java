package ge.azry.sacoalib;

public class SequenceIdGenerator {
  private final int sequenceStart;
  private final int sequenceEnd;

  private int currentSequence;

  public SequenceIdGenerator(int sequenceStart, int sequenceEnd) {
    this.sequenceStart = sequenceStart;
    this.sequenceEnd = sequenceEnd;
    this.currentSequence = sequenceStart;
  }

  public SequenceIdGenerator() {
    this(1, 0xffff);
  }

  public int generate() {
    int sequenceValue = currentSequence;
    currentSequence++;
    if (currentSequence > sequenceEnd) {
      currentSequence = sequenceStart;
    }
    return sequenceValue;
  }
}
