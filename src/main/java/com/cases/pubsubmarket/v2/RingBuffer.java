package com.cases.pubsubmarket.v2;

import java.util.ArrayList;
import java.util.List;

public class RingBuffer<T> {

    private final Integer SIZE = 10000;
    private static Integer sequenceVal = 0;
    private List<T> buffer = new ArrayList<>(SIZE);

    public void add(T instance){
        int index = sequenceVal % SIZE;
        buffer.set(index, instance);
        sequenceVal++;
    }

    public List<T> getFromBuffer(int currentSequence){

        if(currentSequence < sequenceVal - SIZE){
            return buffer;
        }
        else{
            List<T> result = new ArrayList<>();
            for(int i = currentSequence; i<sequenceVal; i++){
                int index = currentSequence % SIZE;
                result.add(buffer.get(index));
            }
           return  result;
        }
    }
}
